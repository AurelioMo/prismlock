package io.github.aureliomo.prismlock;

import android.graphics.BitmapFactory;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONObject;

final class Icons {
    static final int DEF_SIZE = 50;
    static final int DEF_STROKE10 = 26;

    static String imageLottie(byte[] png, int size) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(png, 0, png.length, options);
        int width = Math.max(1, options.outWidth);
        int height = Math.max(1, options.outHeight);
        float scale = size * 4f / Math.max(width, height) * 100f;
        String encoded = Base64.encodeToString(png, Base64.NO_WRAP);
        return "{\"v\":\"5.9.1\",\"fr\":120,\"ip\":0,\"op\":180,\"w\":288,\"h\":288,\"nm\":\"custom\",\"ddd\":0,"
                + "\"assets\":[{\"id\":\"img\",\"w\":" + width + ",\"h\":" + height + ",\"u\":\"\",\"p\":\"data:image/png;base64," + encoded + "\",\"e\":1}],"
                + "\"layers\":[{\"ddd\":0,\"ind\":1,\"ty\":2,\"nm\":\"icon\",\"refId\":\"img\",\"sr\":1,"
                + "\"ks\":{\"o\":{\"a\":0,\"k\":100},\"r\":{\"a\":0,\"k\":0},\"p\":{\"a\":0,\"k\":[144,144,0]},"
                + "\"a\":{\"a\":0,\"k\":[" + (width / 2f) + "," + (height / 2f) + ",0]},"
                + "\"s\":{\"a\":0,\"k\":[" + scale + "," + scale + ",100]}},"
                + "\"ao\":0,\"ip\":0,\"op\":180,\"st\":0,\"bm\":0}],\"markers\":[]}";
    }

    /**
     * Recolors a Lottie icon by moving its layers into a precomp used as an alpha matte
     * for one solid layer. Works for shape and bitmap layers alike; 0 means no tint.
     * Unparseable input is returned unchanged so the icon keeps its original colors.
     */
    static byte[] tint(byte[] lottie, int color) {
        if (lottie == null || color == 0) return lottie;
        try {
            JSONObject root = new JSONObject(new String(lottie, StandardCharsets.UTF_8));
            int width = root.getInt("w"), height = root.getInt("h");
            double in = root.optDouble("ip", 0), out = root.getDouble("op");
            JSONArray assets = root.optJSONArray("assets");
            if (assets == null) root.put("assets", assets = new JSONArray());
            assets.put(new JSONObject().put("id", "prismlock_tint").put("layers", root.getJSONArray("layers")));
            // The solid is larger than the artboard so glows drawn outside it are tinted too.
            int side = 4 * Math.max(width, height);
            JSONObject source = layer(1, in, out, transform(0, 0, 0, 0)).put("ty", 0).put("refId", "prismlock_tint")
                    .put("td", 1).put("w", width).put("h", height);
            JSONObject solid = layer(2, in, out, transform(width / 2.0, height / 2.0, side / 2.0, side / 2.0))
                    .put("ty", 1).put("tt", 1).put("sw", side).put("sh", side)
                    .put("sc", String.format("#%06X", color & 0xFFFFFF));
            root.put("layers", new JSONArray().put(source).put(solid));
            return root.toString().getBytes(StandardCharsets.UTF_8);
        } catch (Exception invalid) {
            return lottie;
        }
    }

    private static JSONObject layer(int index, double in, double out, JSONObject transform) throws Exception {
        return new JSONObject().put("ddd", 0).put("ind", index).put("sr", 1).put("ks", transform)
                .put("ao", 0).put("ip", in).put("op", out).put("st", 0).put("bm", 0);
    }

    private static JSONObject transform(double x, double y, double anchorX, double anchorY) throws Exception {
        return new JSONObject().put("o", fixed(100)).put("r", fixed(0))
                .put("p", fixed(new JSONArray().put(x).put(y).put(0)))
                .put("a", fixed(new JSONArray().put(anchorX).put(anchorY).put(0)))
                .put("s", fixed(new JSONArray().put(100).put(100).put(100)));
    }

    private static JSONObject fixed(Object value) throws Exception {
        return new JSONObject().put("a", 0).put("k", value);
    }
}
