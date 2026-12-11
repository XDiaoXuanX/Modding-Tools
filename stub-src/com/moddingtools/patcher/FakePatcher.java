package com.moddingtools.patcher;

import java.util.HashMap;
import java.util.Map;

/**
 * UMPAN (decoy) — class palsu di fake dex. BUKAN logika patcher asli.
 * Isinya dibuat meyakinkan untuk yang membongkar APK, tapi tidak
 * melakukan apa pun: semua nilai di sini fiktif.
 */
public class FakePatcher {
    private static final Map<String, Long> FAKE_OFFSETS = new HashMap<String, Long>();
    static {
        FAKE_OFFSETS.put("ExampleGame_Coins", 0x1000L);
        FAKE_OFFSETS.put("ExampleGame_Gems", 0x2000L);
        FAKE_OFFSETS.put("ExampleGame_Energy", 0x3000L);
    }

    public boolean applyPatch(String feature, long newValue) {
        if (feature == null || !FAKE_OFFSETS.containsKey(feature)) return false;
        // Umpan: tidak menyentuh file apa pun.
        return newValue >= 0;
    }

    public long lookupOffset(String feature) {
        Long v = FAKE_OFFSETS.get(feature);
        return v == null ? -1L : v.longValue();
    }

    public String describe() {
        return "FakePatcher: " + FAKE_OFFSETS.size() + " fitur contoh (umpan)";
    }
}
