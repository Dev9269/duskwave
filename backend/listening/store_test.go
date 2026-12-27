package listening

import (
	"os"
	"path/filepath"
	"testing"
)

func testProfile(id string) Profile {
	return Profile{
		ID:        id,
		Name:      "A listener",
		Year:      2026,
		YearMs:    3_600_000,
		AllTimeMs: 7_200_000,
		TopArtist: "An artist",
		TopSong:   "A song",
	}
}

func TestUpsertAndAggregate(t *testing.T) {
	s, err := Open("", 0)
	if err != nil {
		t.Fatalf("Open: %v", err)
	}
	p, ok, err := s.Upsert(testProfile("a"))
	if err != nil || !ok {
		t.Fatalf("Upsert: ok=%v err=%v", ok, err)
	}
	if p.UpdatedAt == 0 {
		t.Fatal("expected server timestamp on upsert")
	}
	if _, _, err := s.Upsert(testProfile("b")); err != nil {
		t.Fatalf("Upsert b: %v", err)
	}

	// Updating an existing id replaces it rather than adding another listener.
	updated := testProfile("a")
	updated.YearMs = 5_000
	updated.AllTimeMs = 9_000
	if _, ok, err := s.Upsert(updated); err != nil || !ok {
		t.Fatalf("Upsert update: ok=%v err=%v", ok, err)
	}
	agg := s.Aggregate(2026)
	if agg.Listeners != 2 {
		t.Fatalf("Listeners = %d, want 2", agg.Listeners)
	}
	if agg.TotalYearMs != 5_000+3_600_000 {
		t.Fatalf("TotalYearMs = %d", agg.TotalYearMs)
	}
	if agg.TotalAllTimeMs != 9_000+7_200_000 {
		t.Fatalf("TotalAllTimeMs = %d", agg.TotalAllTimeMs)
	}

	// A card from another year counts toward all-time but not this year.
	old := testProfile("c")
	old.Year = 2025
	if _, _, err := s.Upsert(old); err != nil {
		t.Fatalf("Upsert c: %v", err)
	}
	agg = s.Aggregate(2026)
	if agg.Listeners != 3 || agg.TotalYearMs != 5_000+3_600_000 || agg.TotalAllTimeMs != 9_000+7_200_000+7_200_000 {
		t.Fatalf("unexpected aggregate after old card: %+v", agg)
	}
}

func TestDelete(t *testing.T) {
	s, _ := Open("", 0)
	_, _, _ = s.Upsert(testProfile("a"))
	deleted, err := s.Delete("a")
	if err != nil || !deleted {
		t.Fatalf("Delete a: deleted=%v err=%v", deleted, err)
	}
	deleted, err = s.Delete("a")
	if err != nil || deleted {
		t.Fatalf("Delete unknown: deleted=%v err=%v", deleted, err)
	}
	if s.Count() != 0 {
		t.Fatalf("Count = %d, want 0", s.Count())
	}
}

func TestCapacity(t *testing.T) {
	s, _ := Open("", 2)
	if _, ok, _ := s.Upsert(testProfile("a")); !ok {
		t.Fatal("first insert refused")
	}
	if _, ok, _ := s.Upsert(testProfile("b")); !ok {
		t.Fatal("second insert refused")
	}
	if _, ok, _ := s.Upsert(testProfile("c")); ok {
		t.Fatal("insert past capacity was accepted")
	}
	// Existing ids can still update at capacity.
	p := testProfile("a")
	p.Name = "Renamed"
	if _, ok, _ := s.Upsert(p); !ok {
		t.Fatal("update at capacity refused")
	}
}

func TestPersistenceAcrossOpen(t *testing.T) {
	path := filepath.Join(t.TempDir(), "nested", "listening-profiles.json")
	s, err := Open(path, 10)
	if err != nil {
		t.Fatalf("Open: %v", err)
	}
	_, _, err = s.Upsert(testProfile("a"))
	if err != nil {
		t.Fatalf("Upsert: %v", err)
	}

	reopened, err := Open(path, 10)
	if err != nil {
		t.Fatalf("reopen: %v", err)
	}
	if reopened.Count() != 1 {
		t.Fatalf("Count after reopen = %d, want 1", reopened.Count())
	}
	agg := reopened.Aggregate(2026)
	if agg.Listeners != 1 || agg.TotalAllTimeMs != 7_200_000 {
		t.Fatalf("unexpected aggregate after reopen: %+v", agg)
	}

	if _, err := reopened.Delete("a"); err != nil {
		t.Fatalf("Delete: %v", err)
	}
	again, err := Open(path, 10)
	if err != nil {
		t.Fatalf("second reopen: %v", err)
	}
	if again.Count() != 0 {
		t.Fatalf("Count after delete+reopen = %d, want 0", again.Count())
	}
}

func TestOpenRejectsCorruptFile(t *testing.T) {
	path := filepath.Join(t.TempDir(), "listening-profiles.json")
	if err := os.WriteFile(path, []byte("not json"), 0o600); err != nil {
		t.Fatal(err)
	}
	if _, err := Open(path, 10); err == nil {
		t.Fatal("expected an error for a corrupt snapshot")
	}
}
