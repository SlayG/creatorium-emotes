package dev.curatorium.emotes.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.ImageWriter;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageOutputStream;
import org.junit.jupiter.api.Test;

class EmoteFramesTest {
    /** A 64x64 GIF: frame 1 all red (delay 50 ms), frame 2 a 32x32 blue patch at (32,32) over it (delay 0 -> 100 ms). */
    private static byte[] gif() throws IOException {
        ImageWriter w = ImageIO.getImageWritersByFormatName("gif").next();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ImageOutputStream out = ImageIO.createImageOutputStream(bytes)) {
            w.setOutput(out);
            w.prepareWriteSequence(null);
            w.writeToSequence(frame(64, 64, Color.RED, 0, 0, 5), null);
            w.writeToSequence(frame(32, 32, Color.BLUE, 32, 32, 0), null);
            w.endWriteSequence();
        }
        w.dispose();
        return bytes.toByteArray();
    }

    private static IIOImage frame(int size, int unused, Color c, int x, int y, int delayCs) throws IOException {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(c);
        g.fillRect(0, 0, size, size);
        g.dispose();
        ImageWriter w = ImageIO.getImageWritersByFormatName("gif").next();
        IIOMetadata meta = w.getDefaultImageMetadata(ImageTypeSpecifier.createFromRenderedImage(img), null);
        String fmt = meta.getNativeMetadataFormatName();
        IIOMetadataNode root = (IIOMetadataNode) meta.getAsTree(fmt);
        IIOMetadataNode desc = (IIOMetadataNode) root.getElementsByTagName("ImageDescriptor").item(0);
        desc.setAttribute("imageLeftPosition", Integer.toString(x));
        desc.setAttribute("imageTopPosition", Integer.toString(y));
        IIOMetadataNode gce = (IIOMetadataNode) root.getElementsByTagName("GraphicControlExtension").item(0);
        gce.setAttribute("delayTime", Integer.toString(delayCs));
        gce.setAttribute("disposalMethod", "none");
        meta.setFromTree(fmt, root);
        w.dispose();
        return new IIOImage(img, null, meta);
    }

    @Test
    void decodesAndCompositesGifFrames() throws IOException {
        EmoteFrames f = EmoteFrames.decode(gif());
        assertEquals(2, f.frames().size());
        assertArrayEquals(new int[] { 50, 100 }, f.delaysMs());
        int s = EmoteFrames.SIZE;
        assertEquals(s, f.frames().get(0).getWidth());
        // Frame 2 keeps frame 1's red where it drew nothing, and is blue where it drew.
        assertEquals(Color.RED.getRGB(), f.frames().get(1).getRGB(2, 2));
        assertEquals(Color.BLUE.getRGB(), f.frames().get(1).getRGB(s - 3, s - 3));
        assertEquals(Color.RED.getRGB(), f.frames().get(0).getRGB(s - 3, s - 3));
    }

    @Test
    void picksFrameByTime() throws IOException {
        EmoteFrames f = EmoteFrames.decode(gif());
        assertEquals(0, f.frameAt(0));
        assertEquals(0, f.frameAt(49));
        assertEquals(1, f.frameAt(50));
        assertEquals(1, f.frameAt(149));
        assertEquals(0, f.frameAt(150));
    }

    @Test
    void staticImagesFitTheSquareKeepingShape() throws IOException {
        BufferedImage wide = new BufferedImage(128, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = wide.createGraphics();
        g.setColor(Color.GREEN);
        g.fillRect(0, 0, 128, 64);
        g.dispose();
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(wide, "png", png);
        EmoteFrames f = EmoteFrames.decode(png.toByteArray());
        assertEquals(1, f.frames().size());
        BufferedImage img = f.frames().get(0);
        int s = EmoteFrames.SIZE;
        // 2:1 fits as s x s/2, centred: transparent above and below.
        assertEquals(0, img.getRGB(s / 2, 0) >>> 24);
        assertEquals(Color.GREEN.getRGB(), img.getRGB(s / 2, s / 2));
        assertEquals(0, f.frameAt(12345));
    }
}
