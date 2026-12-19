package com.bkggds.denimg;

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
import java.util.UUID;

/**
 * Small client for public Hugging Face Spaces (Gradio 4, 5 and 6 HTTP API).
 * No third-party library: just HttpURLConnection + org.json.
 */
public final class GradioClient {

    public interface Listener {
        void onStage(int stage, long elapsedMs);
    }

    /** The free GPU (ZeroGPU) quota of a Space is used up. The caller may retry with a CPU model. */
    public static class QuotaException extends IOException {
        public QuotaException(String message) {
            super(message);
        }
    }

    public static final int STAGE_UPLOAD = 0;
    public static final int STAGE_AI = 1;
    public static final int STAGE_DOWNLOAD = 2;

    private static final int CONNECT_TIMEOUT = 20000;
    private static final int CALL_READ_TIMEOUT = 300000;
    private static final int UPLOAD_TIMEOUT = 90000;
    private static final int MAX_DOWNLOAD = 64 * 1024 * 1024;

    private GradioClient() {
    }

    private static String tr(boolean vi, String v, String e) {
        return vi ? v : e;
    }

    private static String stageName(boolean vi, String stage) {
        if ("upload".equals(stage)) return tr(vi, "Tải ảnh lên", "Upload");
        if ("call".equals(stage)) return tr(vi, "Gửi yêu cầu", "Sending request");
        if ("wait".equals(stage)) return tr(vi, "Chờ AI xử lý", "Waiting for the AI");
        return tr(vi, "Tải kết quả", "Download result");
    }

    public static byte[] removeBackground(Models.Model model, byte[] image, String fileName,
                                          String mimeType, boolean vi, Listener listener) throws IOException {
        if (listener != null) listener.onStage(STAGE_UPLOAD, 0);
        String uploadedPath = upload(model, image, fileName, mimeType, vi);

        if (listener != null) listener.onStage(STAGE_AI, 0);
        String resultPath = callAndWait(model, uploadedPath, vi);

        if (listener != null) listener.onStage(STAGE_DOWNLOAD, 0);
        return download(model, resultPath, vi);
    }

    // ------------------------------------------------------------------ upload

    private static String upload(Models.Model model, byte[] data, String fileName, String mimeType,
                                 boolean vi) throws IOException {
        String boundary = "----DenIMG" + UUID.randomUUID().toString().replace("-", "");
        String url = model.base + (model.legacy ? "/upload" : "/gradio_api/upload");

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
                throw new IOException(tr(vi,
                        "Tải ảnh lên máy chủ AI thất bại (HTTP " + code + "). Space có thể đang khởi động lại, hãy thử lại sau ít phút.",
                        "Uploading the image to the AI server failed (HTTP " + code + "). The Space may be restarting, please try again in a few minutes."));
            }
            String body = readAllText(conn.getInputStream());
            try {
                JSONArray arr = new JSONArray(body);
                if (arr.length() == 0) throw new IOException("empty upload");
                Object first = arr.get(0);
                if (first instanceof String) return (String) first;
                if (first instanceof JSONObject) {
                    String p = ((JSONObject) first).optString("path", "");
                    if (!p.isEmpty()) return p;
                }
            } catch (IOException e) {
                throw e;
            } catch (Exception e) {
                // fall through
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

    // -------------------------------------------------------------- call + SSE

    private static String callAndWait(Models.Model model, String uploadedPath, boolean vi) throws IOException {
        String base = model.base + (model.legacy ? "/call/" : "/gradio_api/call/") + model.api;

        JSONObject fileData = new JSONObject();
        JSONArray payload = new JSONArray();
        try {
            fileData.put("path", uploadedPath);
            fileData.put("meta", new JSONObject().put("_type", "gradio.FileData"));
            payload.put(fileData);
            if (model.extra != null) {
                for (String s : model.extra) {
                    if (s == null) payload.put(JSONObject.NULL);
                    else payload.put(s);
                }
            }
        } catch (Exception e) {
            throw new IOException(tr(vi, "Lỗi tạo yêu cầu: ", "Could not build the request: ") + e.getMessage());
        }

        String eventId;
        HttpURLConnection post = open(base, "POST");
        post.setDoOutput(true);
        post.setConnectTimeout(CONNECT_TIMEOUT);
        post.setReadTimeout(UPLOAD_TIMEOUT);
        post.setRequestProperty("Content-Type", "application/json");
        post.setRequestProperty("Accept", "application/json");
        try {
            byte[] body = new JSONObject().put("data", payload).toString().getBytes(StandardCharsets.UTF_8);
            OutputStream os = post.getOutputStream();
            os.write(body);
            os.flush();
            os.close();

            int code = post.getResponseCode();
            if (code < 200 || code >= 300) {
                throw httpError(code, vi);
            }
            String text = readAllText(post.getInputStream());
            try {
                eventId = new JSONObject(text).optString("event_id", "");
            } catch (Exception e) {
                eventId = "";
            }
            if (eventId.isEmpty()) {
                throw new IOException(tr(vi,
                        "Máy chủ AI không nhận yêu cầu (thiếu event_id). Hãy thử lại hoặc chọn model khác.",
                        "The AI server did not accept the request (missing event_id). Try again or choose another model."));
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
            StringBuilder data = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty()) {
                    String payloadText = data.toString().trim();
                    if ("complete".equals(event) || ("".equals(event) && payloadText.startsWith("["))) {
                        return extractResultPath(payloadText, model.resultIndex, vi);
                    }
                    if ("error".equals(event)) {
                        throw friendlyServerError(payloadText, vi);
                    }
                    event = "";
                    data.setLength(0);
                    continue;
                }
                if (line.startsWith("event:")) {
                    event = line.substring(6).trim();
                } else if (line.startsWith("data:")) {
                    String chunk = line.substring(5).trim();
                    if (!chunk.isEmpty() && !"null".equals(chunk)) {
                        if (data.length() > 0) data.append('\n');
                        data.append(chunk);
                    }
                }
            }
            String last = data.toString().trim();
            if (last.startsWith("[")) return extractResultPath(last, model.resultIndex, vi);
            throw new IOException(tr(vi,
                    "Kết nối với máy chủ AI bị ngắt trước khi có kết quả. Hãy thử lại.",
                    "The connection to the AI server was interrupted before a result arrived. Please try again."));
        } catch (IOException e) {
            throw friendly(e, "wait", vi);
        } finally {
            stream.disconnect();
        }
    }

    private static String extractResultPath(String payloadText, int preferredIndex, boolean vi) throws IOException {
        try {
            JSONArray arr = new JSONArray(payloadText);
            while (arr.length() == 1 && arr.opt(0) instanceof JSONArray) {
                arr = arr.getJSONArray(0);
            }
            String picked = pickFile(arr, preferredIndex);
            if (picked != null) return picked;
            for (int i = 0; i < arr.length(); i++) {
                picked = pickFile(arr, i);
                if (picked != null) return picked;
            }
        } catch (Exception e) {
            // fall through
        }
        throw new IOException(tr(vi,
                "AI không trả về ảnh kết quả. Có thể ảnh không hợp lệ hoặc model đang lỗi.",
                "The AI did not return a result image. The image may be invalid or the model may be failing."));
    }

    private static String pickFile(JSONArray arr, int index) {
        try {
            if (index < 0 || index >= arr.length()) return null;
            Object o = arr.opt(index);
            if (o instanceof JSONObject) {
                JSONObject obj = (JSONObject) o;
                String p = obj.optString("path", "");
                if (!p.isEmpty()) return p;
                String url = obj.optString("url", "");
                if (url.startsWith("http")) {
                    return url;
                }
            } else if (o instanceof String) {
                String s = (String) o;
                if (s.startsWith("/tmp/") || s.startsWith("http")) return s;
            } else if (o instanceof JSONArray) {
                return pickFile((JSONArray) o, 0);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static IOException friendlyServerError(String payload, boolean vi) {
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
        if (low.contains("quota") || low.contains("zerogpu") || low.contains("gpu")) {
            return new QuotaException(tr(vi,
                    "GPU miễn phí của Space đang hết hạn mức. Hãy thử lại sau ít phút hoặc chọn model khác.",
                    "The Space's free GPU quota is used up. Try again in a few minutes or choose another model."));
        }
        if (low.contains("timeout") || low.contains("timed out")) {
            return new IOException(tr(vi,
                    "AI xử lý quá lâu. Hãy thử lại hoặc chọn model nhẹ hơn.",
                    "The AI took too long. Try again or choose a lighter model."));
        }
        if (low.contains("no image") || low.contains("empty")) {
            return new IOException(tr(vi,
                    "Không nhận được ảnh. Hãy chọn ảnh khác.",
                    "No image was received. Please choose another image."));
        }
        if (low.contains("queue")) {
            return new IOException(tr(vi,
                    "Hàng đợi của Space đang đầy. Hãy thử lại sau ít phút.",
                    "The Space's queue is full. Please try again in a few minutes."));
        }
        String shortMsg = msg.length() > 160 ? msg.substring(0, 160) + "…" : msg;
        return new IOException(tr(vi, "Model báo lỗi: ", "Model error: ") + shortMsg);
    }

    // ---------------------------------------------------------------- download

    private static byte[] download(Models.Model model, String pathOrUrl, boolean vi) throws IOException {
        String url;
        if (pathOrUrl.startsWith("http")) {
            url = pathOrUrl;
        } else {
            url = model.base + (model.legacy ? "/file=" : "/gradio_api/file=")
                    + pathOrUrl.replace(" ", "%20");
        }
        HttpURLConnection conn = open(url, "GET");
        conn.setConnectTimeout(CONNECT_TIMEOUT);
        conn.setReadTimeout(UPLOAD_TIMEOUT);
        conn.setInstanceFollowRedirects(true);
        try {
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                String alt = model.base + "/file=" + pathOrUrl.replace(" ", "%20");
                if (!alt.equals(url) && !pathOrUrl.startsWith("http")) {
                    conn.disconnect();
                    conn = open(alt, "GET");
                    conn.setConnectTimeout(CONNECT_TIMEOUT);
                    conn.setReadTimeout(UPLOAD_TIMEOUT);
                    code = conn.getResponseCode();
                }
            }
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

    // ----------------------------------------------------------------- helpers

    private static HttpURLConnection open(String url, String method) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setRequestMethod(method);
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) DenIMG/1.5");
        c.setUseCaches(false);
        return c;
    }

    private static String readAllText(InputStream in) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) {
            if (bos.size() + n > 4 * 1024 * 1024) break;
            bos.write(buf, 0, n);
        }
        in.close();
        return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }

    private static String readErrorBody(HttpURLConnection conn) {
        try {
            InputStream es = conn.getErrorStream();
            if (es == null) return "";
            String s = readAllText(es);
            return s.length() > 500 ? s.substring(0, 500) : s;
        } catch (Exception e) {
            return "";
        }
    }

    private static IOException httpError(int code, boolean vi) {
        String hint;
        if (code == 404) {
            hint = tr(vi, "Không tìm thấy model (HTTP 404). Space có thể đã đổi địa chỉ.",
                    "Model not found (HTTP 404). The Space may have moved.");
        } else if (code == 429) {
            hint = tr(vi, "Máy chủ đang giới hạn tần suất (HTTP 429). Hãy thử lại sau ít phút.",
                    "The server is rate limiting (HTTP 429). Please try again in a few minutes.");
        } else if (code == 503) {
            hint = tr(vi, "Space đang ngủ hoặc khởi động lại (HTTP 503). Hãy thử lại sau ít phút.",
                    "The Space is asleep or restarting (HTTP 503). Please try again in a few minutes.");
        } else if (code >= 500) {
            hint = tr(vi, "Máy chủ AI đang lỗi (HTTP " + code + "). Hãy thử lại hoặc chọn model khác.",
                    "The AI server is failing (HTTP " + code + "). Try again or choose another model.");
        } else {
            hint = tr(vi, "Máy chủ AI từ chối yêu cầu (HTTP " + code + ").",
                    "The AI server rejected the request (HTTP " + code + ").");
        }
        return new IOException(hint);
    }

    private static IOException friendly(IOException e, String stage, boolean vi) {
        String st = stageName(vi, stage);
        if (e instanceof UnknownHostException) {
            return new IOException(tr(vi, "Không có kết nối Internet. Kiểm tra Wi-Fi/4G rồi thử lại.",
                    "No Internet connection. Check Wi-Fi/mobile data and try again."));
        }
        if (e instanceof SocketTimeoutException) {
            return new IOException(tr(vi,
                    st + ": quá thời gian chờ. Model có thể đang quá tải, hãy thử lại hoặc chọn model khác.",
                    st + ": timed out. The model may be overloaded, try again or choose another model."));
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
}
