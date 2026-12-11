package com.moddingtools.patcher;

import java.util.ArrayList;
import java.util.List;

/**
 * UMPAN (decoy) — daftar game contoh palsu di fake dex. BUKAN data asli.
 */
public class FakeGameDatabase {
    public static List<String> supportedGames() {
        List<String> games = new ArrayList<String>();
        games.add("ExampleGame");
        games.add("DemoRacer");
        games.add("PuzzleContoh");
        return games;
    }

    public static boolean isSupported(String packageName) {
        return packageName != null && packageName.startsWith("com.contoh.");
    }
}
