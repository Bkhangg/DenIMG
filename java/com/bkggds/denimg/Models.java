package com.bkggds.denimg;

import java.util.ArrayList;
import java.util.List;

/**
 * The free AI models (public Hugging Face Spaces) this app can call.
 * Each entry knows which Space to talk to, which Gradio endpoint to use and
 * where the resulting transparent image sits in the reply.
 */
public final class Models {

    public static final class Model {
        public final String key;
        public final String nameVi;
        public final String nameEn;
        public final String descVi;
        public final String descEn;
        public final String base;
        public final String api;
        public final boolean legacy;      // Gradio 4 style URLs (/upload, /call/x, /file=)
        public final int resultIndex;     // index in the returned outputs
        public final String[] extra;      // extra arguments after the uploaded file (null = JSON null)

        Model(String key, String nameVi, String nameEn, String descVi, String descEn,
              String base, String api, boolean legacy, int resultIndex, String[] extra) {
            this.key = key;
            this.nameVi = nameVi;
            this.nameEn = nameEn;
            this.descVi = descVi;
            this.descEn = descEn;
            this.base = base;
            this.api = api;
            this.legacy = legacy;
            this.resultIndex = resultIndex;
            this.extra = extra;
        }

        public String name(boolean vi) {
            return vi ? nameVi : nameEn;
        }

        public String desc(boolean vi) {
            return vi ? descVi : descEn;
        }
    }

    private static final String NOTLAIN = "https://not-lain-background-removal.hf.space";
    private static final String BRIA14 = "https://briaai-bria-rmbg-1-4.hf.space";
    private static final String REMBG = "https://kenjiedec-rembg.hf.space";
    private static final String SKY = "https://skytnt-anime-remove-background.hf.space";
    private static final String INSPY = "https://gokaygokay-inspyrenet-rembg.hf.space";

    private static Model rembg(String key, String nameVi, String nameEn, String descVi, String descEn,
                               String modelId) {
        return new Model(key, nameVi, nameEn, descVi, descEn, REMBG, "inference", false, 0,
                new String[]{modelId, null, null});
    }

    public static final List<Model> ALL = new ArrayList<>();

    static {
        ALL.add(new Model(
                "auto",
                "Tự động – BiRefNet V2", "Auto – BiRefNet V2",
                "Đa năng & chất lượng cao nhất (GPU miễn phí) cho ảnh thật, anime, cartoon. "
                        + "Nếu GPU hết hạn mức sẽ tự chuyển sang BRIA RMBG 1.4.",
                "All-round top quality (free GPU) for real photos, anime and cartoons. "
                        + "If the GPU quota runs out it automatically switches to BRIA RMBG 1.4.",
                NOTLAIN, "image", false, 1, null));

        ALL.add(new Model(
                "fast",
                "Nhanh – BRIA RMBG 1.4", "Fast – BRIA RMBG 1.4",
                "Xử lý chỉ ~3 giây, viền nét. Hợp ảnh thật, sản phẩm, chân dung, anime & cartoon.",
                "Takes only ~3 seconds with crisp edges. Great for real photos, products, portraits, anime and cartoons.",
                BRIA14, "run", false, 1, null));

        ALL.add(rembg(
                "anime",
                "Anime – ISNet Anime (rembg)", "Anime – ISNet Anime (rembg)",
                "Chuyên anime, manga, tranh vẽ nhân vật. Tách tóc và viền rất gọn.",
                "Made for anime, manga and character art. Very clean hair and edge cut-outs.",
                "isnet-anime"));

        ALL.add(new Model(
                "sky",
                "Anime – SkyTNT ISNet Anime", "Anime – SkyTNT ISNet Anime",
                "Model anime-seg nổi tiếng của SkyTNT (GitHub), chuyên tranh nhân vật anime.",
                "The well-known anime-seg model by SkyTNT (GitHub), built for anime character art.",
                SKY, "rmbg_fn", true, 1, null));

        ALL.add(rembg(
                "cartoon",
                "Cartoon / 3D – BiRefNet", "Cartoon / 3D – BiRefNet",
                "Hoạt hình, 3D, anime, ảnh thật: viền tóc/lông siêu chi tiết. Chậm hơn (~30–40 giây).",
                "Cartoons, 3D, anime and real photos: super detailed hair and fur edges. Slower (~30–40 seconds).",
                "birefnet-general"));

        ALL.add(rembg(
                "portrait",
                "Chân dung – BiRefNet Portrait", "Portrait – BiRefNet Portrait",
                "Tối ưu cho người, tóc, ảnh thẻ, chân dung (~30–40 giây).",
                "Optimised for people, hair, ID photos and portraits (~30–40 seconds).",
                "birefnet-portrait"));

        ALL.add(new Model(
                "real",
                "Ảnh thật – InSPyReNet (GPU)", "Real photos – InSPyReNet (GPU)",
                "Ảnh chụp thật, sản phẩm, đồ vật. Dùng GPU miễn phí, có thể hết hạn mức.",
                "Real-life photos, products and objects. Uses a free GPU that may run out of quota.",
                INSPY, "predict", false, 0, new String[]{"Default"}));

        ALL.add(rembg(
                "general",
                "Nhanh – ISNet General", "Fast – ISNet General",
                "Đa dụng, xử lý nhanh (~3 giây), hợp ảnh thật và đồ vật.",
                "Versatile and fast (~3 seconds), good for real photos and objects.",
                "isnet-general-use"));

        ALL.add(rembg(
                "u2net",
                "Nhẹ – U2Net", "Light – U2Net",
                "Model cổ điển, nhanh (~3 giây), hợp ảnh đơn giản.",
                "Classic model, fast (~3 seconds), good for simple images.",
                "u2net"));

        ALL.add(rembg(
                "human",
                "Người – U2Net Human Seg", "People – U2Net Human Seg",
                "Chuyên tách người khỏi nền.",
                "Specialised in cutting people out of the background.",
                "u2net_human_seg"));

        ALL.add(rembg(
                "lite",
                "Nhanh – BiRefNet Lite", "Fast – BiRefNet Lite",
                "Bản gọn của BiRefNet (~15–20 giây), cân bằng tốc độ và chất lượng.",
                "The lightweight BiRefNet (~15–20 seconds), balancing speed and quality.",
                "birefnet-general-lite"));

        ALL.add(rembg(
                "silueta",
                "Siêu nhẹ – Silueta", "Ultra light – Silueta",
                "Bản U2Net thu gọn, nhanh nhất, hợp ảnh ít chi tiết.",
                "A compact U2Net, the fastest option, good for images with little detail.",
                "silueta"));

        ALL.add(rembg(
                "dis",
                "Chi tiết nhỏ – BiRefNet DIS", "Fine details – BiRefNet DIS",
                "Ảnh có nhiều chi tiết nhỏ, cần độ sắc nét cao (~30–40 giây).",
                "Images with lots of small details that need high sharpness (~30–40 seconds).",
                "birefnet-dis"));
    }

    /** When a GPU Space runs out of free quota, use this CPU model instead (null = no fallback). */
    public static Model fallbackFor(Model m) {
        if (m == null) return null;
        if ("auto".equals(m.key) || "real".equals(m.key)) return byKey("fast");
        return null;
    }

    public static Model byKey(String key) {
        for (Model m : ALL) {
            if (m.key.equals(key)) return m;
        }
        return ALL.get(0);
    }

    private Models() {
    }
}
