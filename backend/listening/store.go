// Package listening stores the small, opt-in listening profile an install may
// sync: a display name and aggregate listening totals.
//
// It is deliberately aggregate only — no play history, no track ids, no
// account, no IP — and the whole set lives in one JSON file so the Always Free
// VM needs no database. Entries are capped so a flood of made-up ids cannot
// grow the file without bound.
package listening

import (
	"encoding/json"
	"errors"
	"os"
	"path/filepath"
	"sort"
	"sync"
	"time"
)

// Profile is one install's synced listening card, as stored on the server.
type Profile struct {
	ID        string `json:"id"`
	Name      string `json:"name"`
	Year      int    `json:"year"`
	YearMs    int64  `json:"yearMs"`
	AllTimeMs int64  `json:"allTimeMs"`
	TopArtist string `json:"topArtist,omitempty"`
	TopSong   string `json:"topSong,omitempty"`
	// UpdatedAt is server time in Unix milliseconds; clients cannot set it.
	UpdatedAt int64 `json:"updatedAt"`
}

// Aggregate is the public, non-identifying summary of every profile. It names
// nobody and carries no ids, so it is safe to expose without authentication.
type Aggregate struct {
	Listeners      int   `json:"listeners"`
	Year           int   `json:"year"`
	TotalYearMs    int64 `json:"totalYearMs"`
	TotalAllTimeMs int64 `json:"totalAllTimeMs"`
	UpdatedAt      int64 `json:"updatedAt"`
}

// Store is a concurrency-safe set of profiles backed by an optional JSON file.
// An empty path keeps it in memory only (tests and local runs).
type Store struct {
	mu         sync.Mutex
	path       string
	maxEntries int
	now        func() int64
	profiles   map[string]Profile
}

// Open loads the snapshot at path, if any. A missing file is an empty store,
// not an error. maxEntries <= 0 means no cap.
func Open(path string, maxEntries int) (*Store, error) {
	s := &Store{
		path:       path,
		maxEntries: maxEntries,
		now:        func() int64 { return time.Now().UnixMilli() },
		profiles:   make(map[string]Profile),
	}
	if path == "" {
		return s, nil
	}
	raw, err := os.ReadFile(path)
	if errors.Is(err, os.ErrNotExist) {
		return s, nil
	}
	if err != nil {
		return nil, err
	}
	if len(raw) == 0 {
		return s, nil
	}
	var list []Profile
	if err := json.Unmarshal(raw, &list); err != nil {
		return nil, err
	}
	for _, p := range list {
		if p.ID != "" {
			s.profiles[p.ID] = p
		}
	}
	return s, nil
}

// Upsert stores p and stamps it with server time. The second result is false
// when the store is at capacity and p is a new id; updates to existing ids are
// always accepted. Nothing is kept if the file cannot be written.
func (s *Store) Upsert(p Profile) (Profile, bool, error) {
	s.mu.Lock()
	defer s.mu.Unlock()
	prev, existed := s.profiles[p.ID]
	if !existed && s.maxEntries > 0 && len(s.profiles) >= s.maxEntries {
		return Profile{}, false, nil
	}
	p.UpdatedAt = s.now()
	s.profiles[p.ID] = p
	if err := s.saveLocked(); err != nil {
		if existed {
			s.profiles[p.ID] = prev
		} else {
			delete(s.profiles, p.ID)
		}
		return Profile{}, false, err
	}
	return p, true, nil
}

// Delete forgets one id. Deleting an unknown id succeeds without writing.
func (s *Store) Delete(id string) (bool, error) {
	s.mu.Lock()
	defer s.mu.Unlock()
	prev, existed := s.profiles[id]
	if !existed {
		return false, nil
	}
	delete(s.profiles, id)
	if err := s.saveLocked(); err != nil {
		s.profiles[id] = prev
		return false, err
	}
	return true, nil
}

// Aggregate sums every stored profile. TotalYearMs only counts profiles whose
// own Year matches year, so a card last synced in an older year contributes
// its all-time total but not a stale "this year" figure.
func (s *Store) Aggregate(year int) Aggregate {
	s.mu.Lock()
	defer s.mu.Unlock()
	out := Aggregate{Listeners: len(s.profiles), Year: year, UpdatedAt: s.now()}
	for _, p := range s.profiles {
		out.TotalAllTimeMs += p.AllTimeMs
		if p.Year == year {
			out.TotalYearMs += p.YearMs
		}
	}
	return out
}

// Count is the number of stored profiles.
func (s *Store) Count() int {
	s.mu.Lock()
	defer s.mu.Unlock()
	return len(s.profiles)
}

// saveLocked writes the whole snapshot atomically. Callers hold s.mu.
func (s *Store) saveLocked() error {
	if s.path == "" {
		return nil
	}
	list := make([]Profile, 0, len(s.profiles))
	for _, p := range s.profiles {
		list = append(list, p)
	}
	sort.Slice(list, func(i, j int) bool { return list[i].ID < list[j].ID })
	raw, err := json.Marshal(list)
	if err != nil {
		return err
	}
	dir := filepath.Dir(s.path)
	if err := os.MkdirAll(dir, 0o755); err != nil {
		return err
	}
	tmp := s.path + ".tmp"
	if err := os.WriteFile(tmp, raw, 0o600); err != nil {
		return err
	}
	if err := os.Rename(tmp, s.path); err != nil {
		_ = os.Remove(tmp)
		return err
	}
	return nil
}
