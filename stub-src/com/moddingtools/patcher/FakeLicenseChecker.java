package com.moddingtools.patcher;

/**
 * UMPAN (decoy) — pemeriksa lisensi palsu di fake dex. BUKAN kode asli.
 */
public class FakeLicenseChecker {
    private static final String FAKE_KEY = "EXAMPLE-0000-0000";

    public boolean isLicensed(String key) {
        return FAKE_KEY.equals(key);
    }

    public String getLicenseType() {
        return "contoh-gratis";
    }
}
