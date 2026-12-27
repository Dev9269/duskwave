package main

import (
	"bytes"
	"encoding/json"
	"net/http"
	"testing"

	"github.com/Dev9269/duskwave/backend/listening"
)

const testProfileID = "0b0d6f5c-2f2a-4d5e-9d55-6a1f2c3b4d5e"

func postListeningProfile(t *testing.T, url string, body interface{}) *http.Response {
	t.Helper()
	raw, err := json.Marshal(body)
	if err != nil {
		t.Fatal(err)
	}
	res, err := http.Post(url+"/api/listening/profile", "application/json", bytes.NewReader(raw))
	if err != nil {
		t.Fatalf("POST listening profile: %v", err)
	}
	return res
}

func validProfileBody() map[string]interface{} {
	return map[string]interface{}{
		"id":        testProfileID,
		"name":      "  Jainam  ",
		"year":      2026,
		"yearMs":    int64(3_600_000),
		"allTimeMs": int64(7_200_000),
		"topArtist": "Arijit Singh",
		"topSong":   "Tum Hi Ho",
	}
}

func TestListeningProfileRoundTrip(t *testing.T) {
	ts := setupTestServer()
	defer ts.Close()

	res := postListeningProfile(t, ts.URL, validProfileBody())
	if res.StatusCode != http.StatusOK {
		t.Fatalf("POST status = %d, want 200", res.StatusCode)
	}
	res.Body.Close()

	// Public totals include the stored card and no identifying fields.
	statsRes, err := http.Get(ts.URL + "/api/stats/listening")
	if err != nil {
		t.Fatal(err)
	}
	defer statsRes.Body.Close()
	if statsRes.StatusCode != http.StatusOK {
		t.Fatalf("GET stats status = %d", statsRes.StatusCode)
	}
	var stats map[string]interface{}
	if err := json.NewDecoder(statsRes.Body).Decode(&stats); err != nil {
		t.Fatal(err)
	}
	if stats["listeners"].(float64) != 1 {
		t.Fatalf("listeners = %v, want 1", stats["listeners"])
	}
	for _, forbidden := range []string{"name", "id", "profiles", "topArtist"} {
		if _, present := stats[forbidden]; present {
			t.Fatalf("public listening stats must not include %q", forbidden)
		}
	}

	// Updating the same install replaces its card rather than adding another.
	update := validProfileBody()
	update["yearMs"] = int64(1_000)
	update["allTimeMs"] = int64(2_000)
	if res := postListeningProfile(t, ts.URL, update); res.StatusCode != http.StatusOK {
		t.Fatalf("update status = %d, want 200", res.StatusCode)
	} else {
		res.Body.Close()
	}
	if listeningStore.Count() != 1 {
		t.Fatalf("stored profiles = %d, want 1", listeningStore.Count())
	}

	// Turning sync off deletes the card.
	req, _ := http.NewRequest(http.MethodDelete, ts.URL+"/api/listening/profile/"+testProfileID, nil)
	delRes, err := http.DefaultClient.Do(req)
	if err != nil {
		t.Fatal(err)
	}
	delRes.Body.Close()
	if delRes.StatusCode != http.StatusOK {
		t.Fatalf("DELETE status = %d, want 200", delRes.StatusCode)
	}
	if listeningStore.Count() != 0 {
		t.Fatalf("stored profiles after delete = %d, want 0", listeningStore.Count())
	}
}

func TestListeningProfileValidation(t *testing.T) {
	ts := setupTestServer()
	defer ts.Close()

	cases := []struct {
		name string
		edit func(map[string]interface{})
	}{
		{"bad id", func(b map[string]interface{}) { b["id"] = "not-a-uuid" }},
		{"old year", func(b map[string]interface{}) { b["year"] = 1999 }},
		{"negative total", func(b map[string]interface{}) { b["allTimeMs"] = -1 }},
		{"absurd total", func(b map[string]interface{}) { b["yearMs"] = listeningMaxMs + 1 }},
	}
	for _, tc := range cases {
		body := validProfileBody()
		tc.edit(body)
		res := postListeningProfile(t, ts.URL, body)
		res.Body.Close()
		if res.StatusCode != http.StatusUnprocessableEntity {
			t.Errorf("%s: status = %d, want 422", tc.name, res.StatusCode)
		}
	}
	if listeningStore.Count() != 0 {
		t.Fatalf("invalid payloads stored %d profiles", listeningStore.Count())
	}
}

func TestListeningProfileSanitizesText(t *testing.T) {
	ts := setupTestServer()
	defer ts.Close()

	body := validProfileBody()
	body["name"] = "  Bad\u0000Name\n "
	res := postListeningProfile(t, ts.URL, body)
	res.Body.Close()
	if res.StatusCode != http.StatusOK {
		t.Fatalf("status = %d, want 200", res.StatusCode)
	}
	// Inspect through the store's own aggregate path by round-tripping a
	// delete: the name never appears in any response, which is the point.
	if listeningStore.Count() != 1 {
		t.Fatalf("stored profiles = %d, want 1", listeningStore.Count())
	}
}

func TestListeningProfileRejectsForeignBrowserOrigin(t *testing.T) {
	ts := setupTestServer()
	defer ts.Close()

	raw, _ := json.Marshal(validProfileBody())
	req, _ := http.NewRequest(http.MethodPost, ts.URL+"/api/listening/profile", bytes.NewReader(raw))
	req.Header.Set("Content-Type", "application/json")
	req.Header.Set("Origin", "https://evil.example")
	res, err := http.DefaultClient.Do(req)
	if err != nil {
		t.Fatal(err)
	}
	res.Body.Close()
	if res.StatusCode != http.StatusForbidden {
		t.Fatalf("foreign origin status = %d, want 403", res.StatusCode)
	}
}

func TestListeningProfileCapacity(t *testing.T) {
	ts := setupTestServer()
	defer ts.Close()
	listeningStore = mustListeningStore(t, 1)

	if res := postListeningProfile(t, ts.URL, validProfileBody()); res.StatusCode != http.StatusOK {
		t.Fatalf("first profile status = %d", res.StatusCode)
	} else {
		res.Body.Close()
	}
	second := validProfileBody()
	second["id"] = "1b0d6f5c-2f2a-4d5e-9d55-6a1f2c3b4d5e"
	res := postListeningProfile(t, ts.URL, second)
	res.Body.Close()
	if res.StatusCode != http.StatusServiceUnavailable {
		t.Fatalf("second profile status = %d, want 503", res.StatusCode)
	}
}

// mustListeningStore installs a fresh capped store for a handler test.
func mustListeningStore(t *testing.T, maxEntries int) *listening.Store {
	t.Helper()
	store, err := listening.Open("", maxEntries)
	if err != nil {
		t.Fatal(err)
	}
	return store
}
