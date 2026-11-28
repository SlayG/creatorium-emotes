package dev.curatorium.emotes.client;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageInputStream;
import org.w3c.dom.Node;

/**
 * An emote's image as square frames of {@link #SIZE} pixels, with each frame's delay. Static
 * images have one frame. Pure Java (no Minecraft classes), so it can run on any thread and in
 * tests.
 */
public record EmoteFrames(List<BufferedImage> frames, int[] delaysMs) {
    /** Frames are scaled to fit this square, keeping their shape. Linear filtering does the rest. */
    public static final int SIZE = 32;
    public static final int MAX_FRAMES = 150;
    /** Browsers treat GIF delays under 20 ms as 100 ms; so do we. */
    private static final int MIN_DELAY_MS = 20;
    private static final int SLOW_DELAY_MS = 100;

    public int totalMs() {
        int t = 0;
        for (int d : delaysMs) t += d;
        return t;
    }

    /** Which frame shows at {@code timeMs} into the loop. */
    public int frameAt(long timeMs) {
        if (frames.size() <= 1) return 0;
        long t = Math.floorMod(timeMs, (long) totalMs());
        for (int i = 0; i < delaysMs.length; i++) {
            t -= delaysMs[i];
            if (t < 0) return i;
        }
        return delaysMs.length - 1;
    }

    public static EmoteFrames decode(byte[] data) throws IOException {
        if (isGif(data)) return decodeGif(data);
        BufferedImage img = ImageIO.read(new ByteArrayInputStream(data));
        if (img == null) throw new IOException("Not an image");
        return new EmoteFrames(List.of(square(img)), new int[] { 0 });
    }

    private static boolean isGif(byte[] d) {
        return d.length > 6 && d[0] == 'G' && d[1] == 'I' && d[2] == 'F';
    }

    private static EmoteFrames decodeGif(byte[] data) throws IOException {
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(data))) {
            Iterator<ImageReader> readers = ImageIO.getImageReadersByFormatName("gif");
            if (!readers.hasNext()) throw new IOException("No GIF reader");
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, false, false);
                int width = -1, height = -1;
                IIOMetadata stream = reader.getStreamMetadata();
                if (stream != null) {
                    Node lsd = child(stream.getAsTree(stream.getNativeMetadataFormatName()), "LogicalScreenDescriptor");
                    if (lsd != null) {
                        width = intAttr(lsd, "logicalScreenWidth", -1);
                        height = intAttr(lsd, "logicalScreenHeight", -1);
                    }
                }
                List<BufferedImage> out = new ArrayList<>();
                List<Integer> delays = new ArrayList<>();
                BufferedImage canvas = null;
                for (int i = 0; i < MAX_FRAMES; i++) {
                    BufferedImage frame;
                    try {
                        frame = reader.read(i);
                    } catch (IndexOutOfBoundsException end) {
                        break;
                    }
                    IIOMetadata meta = reader.getImageMetadata(i);
                    Node root = meta.getAsTree(meta.getNativeMetadataFormatName());
                    Node desc = child(root, "ImageDescriptor");
                    Node gce = child(root, "GraphicControlExtension");
                    int x = desc == null ? 0 : intAttr(desc, "imageLeftPosition", 0);
                    int y = desc == null ? 0 : intAttr(desc, "imageTopPosition", 0);
                    String disposal = gce == null ? "none" : attr(gce, "disposalMethod", "none");
                    int delay = gce == null ? 0 : intAttr(gce, "delayTime", 0) * 10;
                    if (canvas == null) {
                        if (width <= 0 || height <= 0) {
                            width = frame.getWidth() + x;
                            height = frame.getHeight() + y;
                        }
                        canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
                    }
                    BufferedImage before = "restoreToPrevious".equals(disposal) ? copy(canvas) : null;
                    Graphics2D g = canvas.createGraphics();
                    g.drawImage(frame, x, y, null);
                    g.dispose();
                    out.add(square(canvas));
                    delays.add(delay < MIN_DELAY_MS ? SLOW_DELAY_MS : delay);
                    if ("restoreToBackgroundColor".equals(disposal)) {
                        Graphics2D c = canvas.createGraphics();
                        c.setComposite(AlphaComposite.Clear);
                        c.fillRect(x, y, frame.getWidth(), frame.getHeight());
                        c.dispose();
                    } else if (before != null) {
                        canvas = before;
                    }
                }
                if (out.isEmpty()) throw new IOException("GIF has no frames");
                int[] d = delays.stream().mapToInt(Integer::intValue).toArray();
                if (out.size() == 1) d[0] = 0;
                return new EmoteFrames(List.copyOf(out), d);
            } finally {
                reader.dispose();
            }
        }
    }

    /** Scaled to fit a SIZE square, centred, with area averaging for a clean downscale. */
    static BufferedImage square(BufferedImage src) {
        int w = src.getWidth(), h = src.getHeight();
        double scale = Math.min((double) SIZE / w, (double) SIZE / h);
        int sw = Math.max(1, (int) Math.round(w * scale)), sh = Math.max(1, (int) Math.round(h * scale));
        BufferedImage out = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        Image scaled = (sw == w && sh == h) ? src : src.getScaledInstance(sw, sh, Image.SCALE_AREA_AVERAGING);
        g.drawImage(scaled, (SIZE - sw) / 2, (SIZE - sh) / 2, null);
        g.dispose();
        return out;
    }

    private static BufferedImage copy(BufferedImage img) {
        BufferedImage c = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = c.createGraphics();
        g.drawImage(img, 0, 0, null);
        g.dispose();
        return c;
    }

    private static Node child(Node n, String name) {
        for (Node c = n.getFirstChild(); c != null; c = c.getNextSibling()) if (name.equals(c.getNodeName())) return c;
        return null;
    }

    private static String attr(Node n, String name, String def) {
        if (!(n instanceof IIOMetadataNode m)) return def;
        String v = m.getAttribute(name);
        return v == null || v.isEmpty() ? def : v;
    }

    private static int intAttr(Node n, String name, int def) {
        try {
            return Integer.parseInt(attr(n, name, Integer.toString(def)));
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
