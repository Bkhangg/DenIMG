package com.bkggds.denimg;

import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Calls free public Hugging Face Spaces that upscale / restore images with Real-ESRGAN 4x:
 * "RealESRGAN x4 v3" (realesr-general-x4v3, general photos) and
 * "RealESRGAN x4 Plus Anime" (RealESRGAN_x4plus_anime_6B, anime / illustrations).
 * CPU Spaces are preferred so the free ZeroGPU quota of a Space is never a problem.
 */
public final class EnhanceClient {

    public static final int STAGE_UPLOAD = 0;
    public static final int STAGE_AI = 1;
    public static final int STAGE_DOWNLOAD = 2;
    public static final int STAGE_FALLBACK = 3;

    public interface Listener {
        void onStage(int stage);
    }

    /** One enhancement AI the user can pick in the app. */
    public static final class Choice {
        public final String key;
        public final String nameVi;
        public final String nameEn;
        public final String descVi;
        public final String descEn;

        Choice(String key, String nameVi, String nameEn, String descVi, String descEn) {
            this.key = key;
            this.nameVi = nameVi;
            this.nameEn = nameEn;
            this.descVi = descVi;
            this.descEn = descEn;
        }

        public String name(boolean vi) {
            return vi ? nameVi : nameEn;
        }

        public String desc(boolean vi) {
            return vi ? descVi : descEn;
        }
    }

    public static final Choice X4V3 = new Choice(
            "x4v3",
            "RealESRGAN x4 v3",
            "RealESRGAN x4 v3",
            "Real-ESRGAN x4 v3 (realesr-general-x4v3): phóng to 4×, làm nét ảnh thật, chân dung, sản phẩm, phong cảnh. Khác biệt rõ rệt.",
            "Real-ESRGAN x4 v3 (realesr-general-x4v3): 4× upscale and sharpen real photos, portraits, products and scenery. Clearly visible difference.");

    public static final Choice ANIME = new Choice(
            "anime",
            "RealESRGAN x4 Plus Anime",
            "RealESRGAN x4 Plus Anime",
            "Real-ESRGAN x4 Plus Anime (RealESRGAN_x4plus_anime_6B): phóng to 4×, làm nét viền và mảng màu cho anime, manga, tranh vẽ.",
            "Real-ESRGAN x4 Plus Anime (RealESRGAN_x4plus_anime_6B): 4× upscale with crisp lines and colours for anime, manga and illustrations.");

    public static final Choice[] ALL = {X4V3, ANIME};

    public static Choice byKey(String key) {
        for (Choice c : ALL) {
            if (c.key.equals(key)) return c;
        }
        return ALL[0];
    }

    public static final class Result {
        public final byte[] bytes;
        public final Choice choice;
        public final String modelNameVi;
        public final String modelNameEn;
        public final boolean usedFallback;
        /** Upscale level the server was asked for: 2 or 4 (6 is done as 4 on the server + 1.5x locally). */
        public final int serverScale;

        Result(byte[] bytes, Choice choice, String modelNameVi, String modelNameEn, boolean usedFallback,
               int serverScale) {
            this.bytes = bytes;
            this.choice = choice;
            this.modelNameVi = modelNameVi;
            this.modelNameEn = modelNameEn;
            this.usedFallback = usedFallback;
            this.serverScale = serverScale;
        }
    }

    private static final int KIND_THEMAISK = 0; // Gradio 3 /api/predict, returns a base64 data URL
    private static final int KIND_OK = 1;       // Gradio 4/5, Real-ESRGAN on CPU, outputs: [filepath]
    private static final int KIND_GUET = 2;     // Gradio 5, /enhance, outputs: [image]

    private static final class Backend {
        final String base;
        final String api;
        final int kind;
        final String arg;
        final String nameVi;
        final String nameEn;

        Backend(String base, String api, int kind, String arg, String nameVi, String nameEn) {
            this.base = base;
            this.api = api;
            this.kind = kind;
            this.arg = arg;
            this.nameVi = nameVi;
            this.nameEn = nameEn;
        }
    }

    private static final String THEMAISK = "https://themaisk-themaisk-image-upscaler.hf.space";
    private static final String OK = "https://ok25020-real-esrgan-restoration.hf.space";
    private static final String GUET = "https://guetlzy-real-esrgan-demo.hf.space";

    private static final int CONNECT_TIMEOUT = 20000;
    private static final int UPLOAD_TIMEOUT = 90000;
    private static final int CALL_READ_TIMEOUT = 360000;
    private static final int MAX_DOWNLOAD = 96 * 1024 * 1024;
    private static final int MAX_TEXT = 200 * 1024 * 1024;

    private EnhanceClient() {
    }

    private static String tr(boolean vi, String v, String e) {
        return vi ? v : e;
    }

    private static List<Backend> backendsFor(Choice choice) {
        List<Backend> list = new ArrayList<>();
        if (choice == ANIME) {
            // Same official anime model on two CPU Spaces: fast one first, then the stable backup.
            list.add(new Backend(THEMAISK, "predict", KIND_THEMAISK, "RealESRGAN_x4plus_anime_6B",
                    "RealESRGAN x4 Plus Anime", "RealESRGAN x4 Plus Anime"));
            list.add(new Backend(OK, "process_image", KIND_OK, "RealESRGAN_x4plus_anime_6B",
                    "RealESRGAN x4 Plus Anime (dự phòng)", "RealESRGAN x4 Plus Anime (backup)"));
        } else {
            // RealESRGAN x4 v3: fast CPU Space, then a second Space with the same model.
            list.add(new Backend(THEMAISK, "predict", KIND_THEMAISK, "realesr-general-x4v3",
                    "RealESRGAN x4 v3", "RealESRGAN x4 v3"));
            list.add(new Backend(GUET, "enhance", KIND_GUET, "realesr-general-x4v3",
                    "RealESRGAN x4 v3 (dự phòng)", "RealESRGAN x4 v3 (backup)"));
            list.add(new Backend(OK, "process_image", KIND_OK, "RealESRGAN_x4plus",
                    "Real-ESRGAN x4plus (dự phòng)", "Real-ESRGAN x4plus (backup)"));
        }
        return list;
    }

    /**
     * Enhances the image with the chosen Real-ESRGAN model at the requested upscale level.
     * The servers support 2x and 4x; 6x is requested as 4x and resized 1.5x locally by the caller.
     * Tries the model's Spaces in order until one succeeds. Listener callbacks arrive on the calling thread.
     */
    public static Result enhance(Choice choice, int scale, byte[] image, String fileName, String mimeType,
                                 boolean vi, Listener listener) throws IOException {
        int serverScale = scale == 2 ? 2 : 4;
        List<Backend> backends = backendsFor(choice);
        IOException last = null;
        for (int i = 0; i < backends.size(); i++) {
            Backend b = backends.get(i);
            if (i > 0 && listener != null) listener.onStage(STAGE_FALLBACK);
            try {
                byte[] out = runBackend(b, serverScale, image, fileName, mimeType, vi, listener);
                return new Result(out, choice, b.nameVi, b.nameEn, i > 0, serverScale);
            } catch (IOException e) {
                last = e;
                if (isOffline(e)) {
                    throw new IOException(tr(vi,
                            "Không có kết nối Internet. Kiểm tra Wi-Fi/4G rồi thử lại.",
                            "No Internet connection. Check Wi-Fi/mobile data and try again."));
                }
            }
        }
        if (last != null) throw last;
        throw new IOException(tr(vi, "Không nâng cao được ảnh. Hãy thử lại.",
                "Could not enhance the image. Please try again."));
    }

    // ------------------------------------------------------------------ backend

    private static byte[] runBackend(Backend b, int scale, byte[] image, String fileName, String mimeType,
                                     boolean vi, Listener listener) throws IOException {
        if (listener != null) listener.onStage(STAGE_UPLOAD);
        if (b.kind == KIND_THEMAISK) {
            return runTheMaisk(b, scale, image, mimeType, vi, listener);
        }
        String uploaded = upload(b, image, fileName, mimeType, vi);
        JSONObject fileData = new JSONObject();
        try {
            fileData.put("path", uploaded);
            fileData.put("meta", new JSONObject().put("_type", "gradio.FileData"));
        } catch (Exception e) {
            throw new IOException(tr(vi, "Lỗi tạo yêu cầu: ", "Could not build the request: ") + e.getMessage());
        }
        JSONArray data = new JSONArray();
        data.put(fileData);
        try {
            if (b.kind == KIND_OK) {
                data.put(scale + " x original");
                data.put(b.arg);
                data.put(0);
            } else { // KIND_GUET
                data.put(b.arg);
                data.put(scale);
                data.put(false);
            }
        } catch (Exception e) {
            throw new IOException(tr(vi, "Lỗi tạo yêu cầu: ", "Could not build the request: ") + e.getMessage());
        }

        if (listener != null) listener.onStage(STAGE_AI);
        JSONArray outputs = callAndWait(b, data, vi);

        if (listener != null) listener.onStage(STAGE_DOWNLOAD);
        String path = pickPath(outputs, vi);
        String url;
        if (path.startsWith("http")) {
            url = path;
        } else {
            url = b.base + "/gradio_api/file=" + path.replace(" ", "%20");
        }
        return download(url, vi);
    }

    // ------------------------------------------------------ TheMaisk (Gradio 3, base64)

    private static byte[] runTheMaisk(Backend b, int scale, byte[] image, String mimeType, boolean vi,
                                      Listener listener) throws IOException {
        String mime = (mimeType == null || mimeType.isEmpty()) ? "image/png" : mimeType;
        String dataUrl = "data:" + mime + ";base64," + Base64.encodeToString(image, Base64.NO_WRAP);
        JSONArray data = new JSONArray();
        try {
            data.put(dataUrl);
            data.put(b.arg);      // upscaler model
            data.put(0.5);        // denoise strength (used by realesr-general-x4v3)
            data.put(false);      // face enhancement (GFPGAN) off
            data.put(scale);      // 2x or 4x upscale
        } catch (Exception e) {
            throw new IOException(tr(vi, "Lỗi tạo yêu cầu: ", "Could not build the request: ") + e.getMessage());
        }

        if (listener != null) listener.onStage(STAGE_AI);
        String body;
        try {
            JSONObject req = new JSONObject();
            req.put("data", data);
            req.put("fn_index", 1);
            body = req.toString();
        } catch (Exception e) {
            throw new IOException(tr(vi, "Lỗi tạo yêu cầu: ", "Could not build the request: ") + e.getMessage());
        }

        HttpURLConnection post = open(b.base + "/api/predict", "POST");
        post.setDoOutput(true);
        post.setConnectTimeout(CONNECT_TIMEOUT);
        post.setReadTimeout(CALL_READ_TIMEOUT);
        post.setRequestProperty("Content-Type", "application/json");
        post.setRequestProperty("Accept", "application/json");
        String text;
        try {
            byte[] payload = body.getBytes(StandardCharsets.UTF_8);
            OutputStream os = post.getOutputStream();
            os.write(payload);
            os.flush();
            os.close();

            int code = post.getResponseCode();
            if (code < 200 || code >= 300) {
                String err = "";
                try {
                    InputStream es = post.getErrorStream();
                    if (es != null) err = readAllText(es, 64 * 1024);
                } catch (Exception ignored) {
                }
                throw httpErrorWithDetail(code, err, vi);
            }
            text = readAllText(post.getInputStream(), MAX_TEXT);
        } catch (IOException e) {
            throw friendly(e, "call", vi);
        } finally {
            post.disconnect();
        }

        if (listener != null) listener.onStage(STAGE_DOWNLOAD);
        String errField = null;
        try {
            JSONObject res = new JSONObject(text);
            if (res.has("error") && !res.isNull("error")) {
                errField = String.valueOf(res.opt("error"));
            }
            if (errField == null) {
                JSONArray arr = res.optJSONArray("data");
                if (arr != null && arr.length() > 0 && !arr.isNull(0)) {
                    Object first = arr.opt(0);
                    String value = null;
                    if (first instanceof String) {
                        value = (String) first;
                    } else if (first instanceof JSONObject) {
                        JSONObject o = (JSONObject) first;
                        String p = o.optString("path", "");
                        if (!p.isEmpty()) value = p;
                        else value = o.optString("url", "");
                    }
                    if (value != null && !value.isEmpty()) {
                        if (value.startsWith("data:")) {
                            int comma = value.indexOf(',');
                            if (comma > 0) {
                                try {
                                    return Base64.decode(value.substring(comma + 1), Base64.DEFAULT);
                                } catch (Exception e) {
                                    throw new IOException(tr(vi, "Ảnh kết quả trả về không hợp lệ.",
                                            "The returned result image is invalid."));
                                }
                            }
                        } else if (value.startsWith("http")) {
                            return download(value, vi);
                        } else if (value.startsWith("/")) {
                            return download(b.base + "/file=" + value.replace(" ", "%20"), vi);
                        }
                    }
                }
            }
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException(tr(vi, "Máy chủ AI trả về kết quả không hợp lệ. Hãy thử lại.",
                    "The AI server returned an invalid result. Please try again."));
        }
        throw new IOException(tr(vi,
                "AI không trả về ảnh kết quả. Có thể ảnh không hợp lệ hoặc model đang lỗi.",
                "The AI did not return a result image. The image may be invalid or the model may be failing.")
                + (errField == null ? "" : " (" + (errField.length() > 120 ? errField.substring(0, 120) + "…" : errField) + ")"));
    }

    // ------------------------------------------------------ modern Gradio backends

    private static String upload(Backend b, byte[] data, String fileName, String mimeType,
                                 boolean vi) throws IOException {
        String boundary = "----DenIMG" + UUID.randomUUID().toString().replace("-", "");
        String url = b.base + "/gradio_api/upload";
        HttpURLConnection conn = open(url, "POST");
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
        conn.setRequestProperty("Accept", "application/json");
        conn.setConnectTimeout(CONNECT_TIMEOUT);
        conn.setReadTimeout(UPLOAD_TIMEOUT);
        try {
            OutputStream os = conn.getOutputStream();
            String head = "--" + boundary + "\r\n"
                    + "Content-Disposition: form-data; name=\"files\"; filename=\"" + fileName + "\"\r\n"
                    + "Content-Type: " + mimeType + "\r\n\r\n";
            os.write(head.getBytes(StandardCharsets.UTF_8));
            os.write(data);
            String tail = "\r\n--" + boundary + "--\r\n";
            os.write(tail.getBytes(StandardCharsets.UTF_8));
            os.flush();
            os.close();

            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                throw httpError(code, vi);
            }
            String body = readAllText(conn.getInputStream(), 1024 * 1024);
            try {
                JSONArray arr = new JSONArray(body);
                if (arr.length() > 0) {
                    Object first = arr.get(0);
                    if (first instanceof String) return (String) first;
                    if (first instanceof JSONObject) {
                        String p = ((JSONObject) first).optString("path", "");
                        if (!p.isEmpty()) return p;
                    }
                }
            } catch (Exception ignored) {
            }
            throw new IOException(tr(vi,
                    "Máy chủ AI trả về dữ liệu không hợp lệ khi tải ảnh lên. Hãy thử lại.",
                    "The AI server returned invalid data while uploading the image. Please try again."));
        } catch (IOException e) {
            throw friendly(e, "upload", vi);
        } finally {
            conn.disconnect();
        }
    }

    private static JSONArray callAndWait(Backend b, JSONArray data, boolean vi) throws IOException {
        String base = b.base + "/gradio_api/call/" + b.api;
        String eventId;
        HttpURLConnection post = open(base, "POST");
        post.setDoOutput(true);
        post.setConnectTimeout(CONNECT_TIMEOUT);
        post.setReadTimeout(UPLOAD_TIMEOUT);
        post.setRequestProperty("Content-Type", "application/json");
        post.setRequestProperty("Accept", "application/json");
        try {
            byte[] body = new JSONObject().put("data", data).toString().getBytes(StandardCharsets.UTF_8);
            OutputStream os = post.getOutputStream();
            os.write(body);
            os.flush();
            os.close();

            int code = post.getResponseCode();
            if (code < 200 || code >= 300) {
                throw httpError(code, vi);
            }
            String text = readAllText(post.getInputStream(), 1024 * 1024);
            try {
                eventId = new JSONObject(text).optString("event_id", "");
            } catch (Exception e) {
                eventId = "";
            }
            if (eventId.isEmpty()) {
                throw new IOException(tr(vi,
                        "Máy chủ AI không nhận yêu cầu (thiếu event_id). Hãy thử lại.",
                        "The AI server did not accept the request (missing event_id). Please try again."));
            }
        } catch (IOException e) {
            throw friendly(e, "call", vi);
        } catch (Exception e) {
            throw new IOException(tr(vi, "Lỗi gửi yêu cầu: ", "Could not send the request: ") + e.getMessage());
        } finally {
            post.disconnect();
        }

        HttpURLConnection stream = open(base + "/" + eventId, "GET");
        stream.setRequestProperty("Accept", "text/event-stream");
        stream.setConnectTimeout(CONNECT_TIMEOUT);
        stream.setReadTimeout(CALL_READ_TIMEOUT);
        try {
            int code = stream.getResponseCode();
            if (code < 200 || code >= 300) {
                throw httpError(code, vi);
            }
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(stream.getInputStream(), StandardCharsets.UTF_8), 8192);
            String event = "";
            StringBuilder buf = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty()) {
                    JSONArray parsed = handleEvent(event, buf.toString().trim(), vi);
                    if (parsed != null) return parsed;
                    event = "";
                    buf.setLength(0);
                    continue;
                }
                if (line.startsWith("event:")) {
                    event = line.substring(6).trim();
                } else if (line.startsWith("data:")) {
                    String chunk = line.substring(5).trim();
                    if (!chunk.isEmpty()) {
                        if (buf.length() > 0) buf.append('\n');
                        buf.append(chunk);
                    }
                }
            }
            JSONArray parsed = handleEvent(event, buf.toString().trim(), vi);
            if (parsed != null) return parsed;
            throw new IOException(tr(vi,
                    "Kết nối với máy chủ AI bị ngắt trước khi có kết quả. Hãy thử lại.",
                    "The connection to the AI server was interrupted before a result arrived. Please try again."));
        } catch (IOException e) {
            throw friendly(e, "wait", vi);
        } finally {
            stream.disconnect();
        }
    }

    /** Returns parsed outputs on "complete"; throws on "error"; null for heartbeats. */
    private static JSONArray handleEvent(String event, String data, boolean vi) throws IOException {
        if ("error".equals(event)) {
            throw serverError(data, vi);
        }
        boolean complete = "complete".equals(event) || ("".equals(event) && data.startsWith("["));
        if (!complete) return null;
        try {
            return new JSONArray(data);
        } catch (Exception e) {
            throw new IOException(tr(vi,
                    "Máy chủ AI trả về kết quả không hợp lệ. Hãy thử lại.",
                    "The AI server returned an invalid result. Please try again."));
        }
    }

    private static String pickPath(JSONArray outputs, boolean vi) throws IOException {
        String picked = fileIn(outputs, 0);
        if (picked == null) {
            for (int i = 1; i < outputs.length(); i++) {
                picked = fileIn(outputs, i);
                if (picked != null) break;
            }
        }
        if (picked == null || picked.isEmpty()) {
            throw new IOException(tr(vi,
                    "AI không trả về ảnh kết quả. Có thể ảnh không hợp lệ hoặc model đang lỗi.",
                    "The AI did not return a result image. The image may be invalid or the model may be failing."));
        }
        return picked;
    }

    private static String fileIn(JSONArray arr, int index) {
        try {
            if (index < 0 || index >= arr.length()) return null;
            Object o = arr.opt(index);
            if (o instanceof JSONObject) {
                JSONObject obj = (JSONObject) o;
                String p = obj.optString("path", "");
                if (!p.isEmpty()) return p;
                String url = obj.optString("url", "");
                if (url.startsWith("http")) return url;
            } else if (o instanceof JSONArray) {
                return fileIn((JSONArray) o, 0);
            } else if (o instanceof String) {
                String s = (String) o;
                if (s.startsWith("/tmp/") || s.startsWith("http")) return s;
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static byte[] download(String url, boolean vi) throws IOException {
        HttpURLConnection conn = open(url, "GET");
        conn.setConnectTimeout(CONNECT_TIMEOUT);
        conn.setReadTimeout(CALL_READ_TIMEOUT);
        conn.setInstanceFollowRedirects(true);
        try {
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new IOException(tr(vi,
                        "Không tải được ảnh kết quả từ máy chủ (HTTP " + code + ").",
                        "Could not download the result image from the server (HTTP " + code + ")."));
            }
            InputStream in = conn.getInputStream();
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n, total = 0;
            while ((n = in.read(buf)) != -1) {
                total += n;
                if (total > MAX_DOWNLOAD) {
                    throw new IOException(tr(vi, "Ảnh kết quả quá lớn.", "The result image is too large."));
                }
                bos.write(buf, 0, n);
            }
            in.close();
            byte[] out = bos.toByteArray();
            if (out.length == 0) {
                throw new IOException(tr(vi, "Ảnh kết quả rỗng.", "The result image is empty."));
            }
            return out;
        } catch (IOException e) {
            throw friendly(e, "download", vi);
        } finally {
            conn.disconnect();
        }
    }

    // ----------------------------------------------------------------- errors

    private static IOException serverError(String payload, boolean vi) {
        if (payload == null || payload.isEmpty() || "null".equals(payload)) {
            return new IOException(tr(vi,
                    "Model đang bận hoặc không xử lý được ảnh này.",
                    "The model is busy or could not process this image."));
        }
        String msg = payload;
        try {
            JSONObject obj = new JSONObject(payload);
            if (obj.has("error")) msg = String.valueOf(obj.opt("error"));
            else if (obj.has("message")) msg = String.valueOf(obj.opt("message"));
        } catch (Exception notAnObject) {
            try {
                Object parsed = new JSONArray(payload).opt(0);
                if (parsed instanceof String) msg = (String) parsed;
                else if (parsed != null) msg = parsed.toString();
            } catch (Exception e) {
                if (msg.startsWith("\"") && msg.endsWith("\"") && msg.length() > 1) {
                    msg = msg.substring(1, msg.length() - 1);
                }
            }
        }
        String low = msg.toLowerCase();
        if (low.contains("quota") || low.contains("zerogpu") || low.contains("gpu")
                || low.contains("exceeded") || low.contains("no face") || low.contains("not found")) {
            return new IOException(tr(vi,
                    "Model chính không xử lý được ảnh này.",
                    "The main model could not process this image."));
        }
        if (low.contains("timeout") || low.contains("timed out")) {
            return new IOException(tr(vi, "AI xử lý quá lâu. Hãy thử lại.",
                    "The AI took too long. Please try again."));
        }
        String shortMsg = msg.length() > 160 ? msg.substring(0, 160) + "…" : msg;
        return new IOException(tr(vi, "Model báo lỗi: ", "Model error: ") + shortMsg);
    }

    private static IOException httpError(int code, boolean vi) {
        return httpErrorWithDetail(code, "", vi);
    }

    private static IOException httpErrorWithDetail(int code, String detail, boolean vi) {
        String hint;
        if (code == 404) {
            hint = tr(vi, "Không tìm thấy model (HTTP 404).", "Model not found (HTTP 404).");
        } else if (code == 429) {
            hint = tr(vi, "Máy chủ đang giới hạn tần suất (HTTP 429). Hãy thử lại sau ít phút.",
                    "The server is rate limiting (HTTP 429). Please try again in a few minutes.");
        } else if (code == 503) {
            hint = tr(vi, "Space đang ngủ hoặc khởi động lại (HTTP 503). Hãy thử lại sau ít phút.",
                    "The Space is asleep or restarting (HTTP 503). Please try again in a few minutes.");
        } else if (code >= 500) {
            hint = tr(vi, "Máy chủ AI đang lỗi (HTTP " + code + ").",
                    "The AI server is failing (HTTP " + code + ").");
        } else {
            hint = tr(vi, "Máy chủ AI từ chối yêu cầu (HTTP " + code + ").",
                    "The AI server rejected the request (HTTP " + code + ").");
        }
        if (detail != null && !detail.trim().isEmpty()) {
            String d = detail.trim();
            try {
                JSONObject o = new JSONObject(d);
                String e = o.optString("error", o.optString("detail", ""));
                if (!e.isEmpty()) d = e;
            } catch (Exception ignored) {
            }
            if (d.length() > 140) d = d.substring(0, 140) + "…";
            hint = hint + " " + d;
        }
        return new IOException(hint);
    }

    private static String stageName(boolean vi, String stage) {
        if ("upload".equals(stage)) return tr(vi, "Tải ảnh lên", "Upload");
        if ("call".equals(stage)) return tr(vi, "Gửi yêu cầu", "Sending request");
        if ("wait".equals(stage)) return tr(vi, "Chờ AI xử lý", "Waiting for the AI");
        return tr(vi, "Tải kết quả", "Download result");
    }

    private static boolean isOffline(Throwable t) {
        Throwable c = t;
        while (c != null) {
            if (c instanceof UnknownHostException) return true;
            c = c.getCause();
        }
        return false;
    }

    private static IOException friendly(IOException e, String stage, boolean vi) {
        String st = stageName(vi, stage);
        if (isOffline(e)) {
            return new IOException(tr(vi, "Không có kết nối Internet. Kiểm tra Wi-Fi/4G rồi thử lại.",
                    "No Internet connection. Check Wi-Fi/mobile data and try again."));
        }
        if (e instanceof SocketTimeoutException) {
            return new IOException(tr(vi,
                    st + ": quá thời gian chờ. Model có thể đang quá tải, hãy thử lại.",
                    st + ": timed out. The model may be overloaded, please try again."));
        }
        if (e instanceof ConnectException) {
            return new IOException(tr(vi, "Không kết nối được máy chủ AI. Kiểm tra mạng rồi thử lại.",
                    "Could not connect to the AI server. Check your network and try again."));
        }
        String m = e.getMessage();
        if (m == null || m.trim().isEmpty()) {
            return new IOException(tr(vi, st + ": lỗi mạng không xác định. Hãy thử lại.",
                    st + ": unknown network error. Please try again."));
        }
        return e;
    }

    // ----------------------------------------------------------------- helpers

    private static HttpURLConnection open(String url, String method) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setRequestMethod(method);
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) DenIMG/1.8");
        c.setUseCaches(false);
        return c;
    }

    private static String readAllText(InputStream in, int cap) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) != -1) {
            if (bos.size() + n > cap) throw new IOException("response too large");
            bos.write(buf, 0, n);
        }
        in.close();
        return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }
}
