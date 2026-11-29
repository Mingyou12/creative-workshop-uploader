package com.gmod.workshop;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.regex.Pattern;
import java.util.zip.CRC32;

/** GMAD v3 writer compatible with Facepunch gmad. */
public class GmaPacker {
    private static final String[] WHITELIST = {
        "lua/*.lua",
        "scenes/*.vcd",
        "particles/*.pcf",
        "resource/fonts/*.ttf",
        "scripts/vehicles/*.txt",
        "resource/localization/*/*.properties",
        "maps/*.bsp",
        "maps/*.lmp",
        "maps/*.nav",
        "maps/*.ain",
        "maps/thumb/*.png",
        "sound/*.wav",
        "sound/*.mp3",
        "sound/*.ogg",
        "materials/*.vmt",
        "materials/*.vtf",
        "materials/*.png",
        "materials/*.jpg",
        "materials/*.jpeg",
        "materials/colorcorrection/*.raw",
        "models/*.mdl",
        "models/*.phy",
        "models/*.ani",
        "models/*.vvd",
        "models/*.vtx",
        "!models/*.sw.vtx",
        "!models/*.360.vtx",
        "!models/*.xbox.vtx",
        "gamemodes/*/*.txt",
        "!gamemodes/*/*/*.txt",
        "gamemodes/*/*.fgd",
        "!gamemodes/*/*/*.fgd",
        "gamemodes/*/logo.png",
        "gamemodes/*/icon24.png",
        "gamemodes/*/gamemode/*.lua",
        "gamemodes/*/entities/effects/*.lua",
        "gamemodes/*/entities/weapons/*.lua",
        "gamemodes/*/entities/entities/*.lua",
        "gamemodes/*/backgrounds/*.png",
        "gamemodes/*/backgrounds/*.jpg",
        "gamemodes/*/backgrounds/*.jpeg",
        "gamemodes/*/content/models/*.mdl",
        "gamemodes/*/content/models/*.phy",
        "gamemodes/*/content/models/*.ani",
        "gamemodes/*/content/models/*.vvd",
        "gamemodes/*/content/models/*.vtx",
        "!gamemodes/*/content/models/*.sw.vtx",
        "!gamemodes/*/content/models/*.360.vtx",
        "!gamemodes/*/content/models/*.xbox.vtx",
        "gamemodes/*/content/materials/*.vmt",
        "gamemodes/*/content/materials/*.vtf",
        "gamemodes/*/content/materials/*.png",
        "gamemodes/*/content/materials/*.jpg",
        "gamemodes/*/content/materials/*.jpeg",
        "gamemodes/*/content/materials/colorcorrection/*.raw",
        "gamemodes/*/content/scenes/*.vcd",
        "gamemodes/*/content/particles/*.pcf",
        "gamemodes/*/content/resource/fonts/*.ttf",
        "gamemodes/*/content/scripts/vehicles/*.txt",
        "gamemodes/*/content/resource/localization/*/*.properties",
        "gamemodes/*/content/maps/*.bsp",
        "gamemodes/*/content/maps/*.nav",
        "gamemodes/*/content/maps/*.ain",
        "gamemodes/*/content/maps/thumb/*.png",
        "gamemodes/*/content/sound/*.wav",
        "gamemodes/*/content/sound/*.mp3",
        "gamemodes/*/content/sound/*.ogg",
        "data_static/*.txt",
        "data_static/*.dat",
        "data_static/*.json",
        "data_static/*.xml",
        "data_static/*.csv",
        "shaders/fxc/*.vcs"
    };

    private static final Set<String> VALID_TYPES = new HashSet<>(Arrays.asList(
        "gamemode", "map", "weapon", "vehicle", "npc", "entity", "tool", "effects",
        "model", "servercontent"
    ));

    private static class AddonInfo {
        String title;
        String description;
        String type;
        List<String> tags = new ArrayList<>();
        List<String> ignores = new ArrayList<>();
    }

    public static void pack(File folder, String fallbackTitle, String fallbackDesc, File out) throws IOException {
        AddonInfo info = readAddonInfo(folder, fallbackTitle, fallbackDesc);
        List<File> files = new ArrayList<>();
        collect(folder, folder, files, info);
        Collections.sort(files, Comparator.comparing(f -> rel(folder, f).toLowerCase(Locale.ROOT)));
        if (files.isEmpty()) throw new IOException("没有可打包的有效文件");

        // File CRC32 values are written before the data section.
        Map<String, Long> fileCrc = new HashMap<>();
        for (File f : files) {
            fileCrc.put(rel(folder, f), crcFile(f));
        }

        try (RandomAccessFile raf = new RandomAccessFile(out, "rw")) {
            raf.setLength(0);
            CRC32 addonCrc = new CRC32();

            writeBytes(raf, addonCrc, "GMAD".getBytes(StandardCharsets.US_ASCII));
            writeByte(raf, addonCrc, 3);
            writeLong(raf, addonCrc, 0L); // steamid, unused by gmad
            writeLong(raf, addonCrc, System.currentTimeMillis() / 1000L);
            writeByte(raf, addonCrc, 0); // required content: none
            writeNul(raf, addonCrc, info.title);
            writeNul(raf, addonCrc, buildDescription(info));
            writeNul(raf, addonCrc, "Author Name"); // gmad writes this unused placeholder
            writeInt(raf, addonCrc, 1); // addon version

            int index = 1;
            for (File f : files) {
                String path = rel(folder, f).toLowerCase(Locale.ROOT);
                writeInt(raf, addonCrc, index++);
                writeNul(raf, addonCrc, path);
                writeLong(raf, addonCrc, f.length());
                writeInt(raf, addonCrc, fileCrc.get(rel(folder, f)).intValue());
            }
            writeInt(raf, addonCrc, 0); // end of file list

            for (File f : files) {
                try (InputStream in = new FileInputStream(f)) {
                    byte[] buf = new byte[65536];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        raf.write(buf, 0, n);
                        addonCrc.update(buf, 0, n);
                    }
                }
            }

            // Whole-file CRC32 required by official gmad.
            writeRawInt(raf, (int) addonCrc.getValue());
        }
    }

    private static AddonInfo readAddonInfo(File folder, String fallbackTitle, String fallbackDesc)
            throws IOException {
        AddonInfo info = new AddonInfo();
        info.title = fallbackTitle == null ? "" : fallbackTitle.trim();
        info.description = fallbackDesc == null ? "" : fallbackDesc;
        info.type = "tool";

        File addonJson = new File(folder, "addon.json");
        if (!addonJson.isFile()) {
            if (info.title.isEmpty()) info.title = folder.getName();
            return info;
        }

        String json = new String(Files.readAllBytes(addonJson.toPath()), StandardCharsets.UTF_8);
        if (json.startsWith("\uFEFF")) json = json.substring(1);
        try {
            JSONObject root = new JSONObject(json);
            String title = root.optString("title", "").trim();
            if (!title.isEmpty()) info.title = title;
            String description = root.optString("description", "");
            if (!description.isEmpty()) info.description = description;
            String type = root.optString("type", "").trim().toLowerCase(Locale.ROOT);
            if (!type.isEmpty() && VALID_TYPES.contains(type)) info.type = type;

            JSONArray tags = root.optJSONArray("tags");
            if (tags != null) {
                for (int i = 0; i < tags.length() && info.tags.size() < 2; i++) {
                    String tag = tags.optString(i, "").trim();
                    if (!tag.isEmpty()) info.tags.add(tag);
                }
            }
            JSONArray ignores = root.optJSONArray("ignore");
            if (ignores != null) {
                for (int i = 0; i < ignores.length(); i++) {
                    String ignore = ignores.optString(i, "").trim();
                    if (!ignore.isEmpty()) info.ignores.add(ignore.replace('\\', '/').toLowerCase(Locale.ROOT));
                }
            }
        } catch (Throwable ignored) {
            // Keep fallback metadata if addon.json is incomplete.
        }
        if (info.title.isEmpty()) info.title = folder.getName();
        return info;
    }

    private static String buildDescription(AddonInfo info) {
        try {
            JSONObject root = new JSONObject();
            root.put("description", info.description == null ? "" : info.description);
            root.put("type", info.type);
            JSONArray tags = new JSONArray();
            for (String tag : info.tags) tags.put(tag);
            root.put("tags", tags);
            return root.toString();
        } catch (Throwable ignored) {
            return "{\"description\":\"\",\"type\":\"tool\",\"tags\":[]}";
        }
    }

    private static void collect(File root, File dir, List<File> out, AddonInfo info) {
        File[] list = dir.listFiles();
        if (list == null) return;
        for (File f : list) {
            if (f.isDirectory()) {
                collect(root, f, out, info);
            } else if (f.isFile()) {
                String rel = rel(root, f).replace('\\', '/');
                String lower = rel.toLowerCase(Locale.ROOT);
                if (lower.equals("addon.json")) continue;
                if (f.length() <= 0) continue;
                if (lower.startsWith(".") || lower.contains("/.")) continue;
                if (lower.endsWith("thumbs.db") || lower.endsWith("desktop.ini")) continue;
                if (lower.equals(".ds_store") || lower.endsWith("/.ds_store")) continue;
                if (isIgnored(lower, info.ignores)) continue;
                if (!isWhitelisted(lower)) continue;
                out.add(f);
            }
        }
    }

    private static boolean isIgnored(String path, List<String> ignores) {
        for (String pattern : ignores) {
            if (wildcardMatch(pattern, path)) return true;
        }
        return false;
    }

    private static boolean isWhitelisted(String path) {
        boolean valid = false;
        for (String pattern : WHITELIST) {
            if (pattern.startsWith("!")) {
                if (wildcardMatch(pattern.substring(1), path)) valid = false;
            } else if (wildcardMatch(pattern, path)) {
                valid = true;
            }
        }
        return valid;
    }

    private static boolean wildcardMatch(String pattern, String text) {
        StringBuilder regex = new StringBuilder("^");
        for (int i = 0; i < pattern.length(); i++) {
            char c = pattern.charAt(i);
            if (c == '*') regex.append(".*");
            else if (c == '?') regex.append('.');
            else regex.append(Pattern.quote(String.valueOf(c)));
        }
        regex.append('$');
        return Pattern.compile(regex.toString(), Pattern.CASE_INSENSITIVE).matcher(text).matches();
    }

    private static String rel(File root, File f) {
        return root.toPath().relativize(f.toPath()).toString().replace('\\', '/');
    }

    private static long crcFile(File file) throws IOException {
        CRC32 crc = new CRC32();
        try (InputStream in = new FileInputStream(file)) {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) crc.update(buf, 0, n);
        }
        return crc.getValue();
    }

    private static void writeBytes(RandomAccessFile f, CRC32 crc, byte[] b) throws IOException {
        f.write(b);
        crc.update(b);
    }

    private static void writeByte(RandomAccessFile f, CRC32 crc, int v) throws IOException {
        f.writeByte(v);
        crc.update(v);
    }

    private static void writeNul(RandomAccessFile f, CRC32 crc, String s) throws IOException {
        writeBytes(f, crc, s.getBytes(StandardCharsets.UTF_8));
        writeByte(f, crc, 0);
    }

    private static void writeInt(RandomAccessFile f, CRC32 crc, int v) throws IOException {
        byte[] b = new byte[]{(byte) v, (byte) (v >>> 8), (byte) (v >>> 16), (byte) (v >>> 24)};
        writeBytes(f, crc, b);
    }

    private static void writeLong(RandomAccessFile f, CRC32 crc, long v) throws IOException {
        byte[] b = new byte[8];
        for (int i = 0; i < 8; i++) b[i] = (byte) (v >>> (i * 8));
        writeBytes(f, crc, b);
    }

    private static void writeRawInt(RandomAccessFile f, int v) throws IOException {
        f.writeInt(Integer.reverseBytes(v));
    }
}
