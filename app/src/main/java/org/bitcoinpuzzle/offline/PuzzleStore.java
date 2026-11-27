package org.bitcoinpuzzle.offline;

import android.content.Context;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class PuzzleStore {
    public static List<Puzzle> load(Context context, String asset) throws Exception {
        List<Puzzle> rows = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(context.getAssets().open(asset), StandardCharsets.UTF_8))) {
            String line; boolean header=true;
            while ((line=r.readLine())!=null) {
                if (header) { header=false; continue; }
                String[] c=line.split(",",-1);
                if (c.length<6) continue;
                rows.add(new Puzzle(Integer.parseInt(c[0]),c[1],c[2],c[3],c[4],c[5]));
            }
        }
        return rows;
    }
    private PuzzleStore() {}
}
