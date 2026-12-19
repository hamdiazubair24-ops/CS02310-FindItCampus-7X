package com.ijma.finditcampus;

import android.content.Context;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Turns a pasted link into a local image file. Call from a background thread. */
public final class LinkImageLoader {
    private static final int MAX_BYTES = 12 * 1024 * 1024;
    private LinkImageLoader() { }

    public static Uri download(Context context, String link) throws Exception {
        byte[] bytes = fetch(link.trim(), true);
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, bounds);
        if (bounds.outWidth <= 0) throw new Exception("It is not a supported picture.");
        File file = File.createTempFile("link_", ".img", context.getCacheDir());
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(bytes);
        }
        return Uri.fromFile(file);
    }

    private static byte[] fetch(String link, boolean followPage) throws Exception {
        if (link.startsWith("data:image/") && link.contains("base64,")) {
            return Base64.decode(link.substring(link.indexOf("base64,") + 7), Base64.DEFAULT);
        }
        // Google Images result links carry the real picture address in "imgurl".
        Uri parsed = Uri.parse(link);
        if (parsed.isHierarchical() && parsed.getQueryParameter("imgurl") != null) {
            link = parsed.getQueryParameter("imgurl");
        }
        // Google Drive share links open a web page; ask for the picture instead.
        Matcher drive = Pattern.compile("drive\\.google\\.com/file/d/([^/?]+)").matcher(link);
        if (drive.find()) link = "https://drive.google.com/thumbnail?sz=w1600&id=" + drive.group(1);
        // Android blocks plain http, and a link without a scheme is common when copying.
        if (link.startsWith("http://")) link = "https://" + link.substring(7);
        else if (!link.startsWith("https://")) link = "https://" + link;

        HttpURLConnection connection = (HttpURLConnection) new URL(link).openConnection();
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(20000);
        connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) FindItCampus/1.0");
        connection.setRequestProperty("Accept", "image/*,text/html;q=0.8");
        try {
            int code = connection.getResponseCode();
            if (code != 200) throw new Exception("The website refused the request (" + code + ").");
            String type = connection.getContentType();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (InputStream in = connection.getInputStream()) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                    if (out.size() > MAX_BYTES) throw new Exception("The file is too large.");
                }
            }
            // A normal web page: use the preview picture it declares, if any.
            if (followPage && type != null && type.startsWith("text/html")) {
                String html = out.toString("UTF-8");
                Matcher tag = Pattern.compile("<meta[^>]+og:image[\"'][^>]*>").matcher(html);
                if (tag.find()) {
                    Matcher content = Pattern.compile("content=[\"']([^\"']+)").matcher(tag.group());
                    if (content.find()) {
                        String image = content.group(1).replace("&amp;", "&");
                        return fetch(new URL(new URL(link), image).toString(), false);
                    }
                }
                throw new Exception("It is a web page with no picture. Long-press the picture and copy the image address.");
            }
            return out.toByteArray();
        } finally {
            connection.disconnect();
        }
    }
}
