package com.visualpathit.account.serviceTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import com.visualpathit.account.model.Image;
import com.visualpathit.account.repository.ImageRepository;
import com.visualpathit.account.service.ImageService;

@ExtendWith(MockitoExtension.class)
class ImageServiceTest {

    @Mock
    private ImageRepository imageRepository;

    @InjectMocks
    private ImageService imageService;

    private static byte[] picture(final String format, final int w, final int h) throws Exception {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, format, out);
        return out.toByteArray();
    }

    @Test
    void formatIsRecognisedFromTheBytes() throws Exception {
        assertEquals("image/jpeg", ImageService.detectType(picture("jpg", 10, 10)));
        assertEquals("image/png", ImageService.detectType(picture("png", 10, 10)));
        assertEquals("image/gif", ImageService.detectType(picture("gif", 10, 10)));
        assertEquals("image/webp", ImageService.detectType("RIFF\0\0\0\0WEBPVP8 ".getBytes()));
        assertNull(ImageService.detectType("<?php echo 'hi'; ?>".getBytes()));
    }

    @Test
    void nonPicturesAreRejected() {
        MockMultipartFile file = new MockMultipartFile("image", "cat.jpg", "image/jpeg", "not really a jpeg".getBytes());
        assertThrows(ImageService.InvalidImageException.class, () -> imageService.store(file, 1L, ImageService.Kind.POST));
    }

    @Test
    void noFileMeansNoImage() {
        assertNull(imageService.store((MockMultipartFile) null, 1L, ImageService.Kind.POST));
    }

    @Test
    void bigPhotosAreScaledDown() throws Exception {
        when(imageRepository.save(any(Image.class))).thenAnswer(inv -> inv.getArgument(0));
        imageService.store(picture("jpg", 4000, 3000), 1L, ImageService.Kind.POST);
        ArgumentCaptor<Image> saved = ArgumentCaptor.forClass(Image.class);
        org.mockito.Mockito.verify(imageRepository).save(saved.capture());
        assertTrue(saved.getValue().getWidth() <= 1600, "width " + saved.getValue().getWidth());
        assertEquals("image/jpeg", saved.getValue().getContentType());
    }

    @Test
    void avatarsAreCroppedSquare() throws Exception {
        when(imageRepository.save(any(Image.class))).thenAnswer(inv -> inv.getArgument(0));
        imageService.store(picture("png", 900, 500), 1L, ImageService.Kind.AVATAR);
        ArgumentCaptor<Image> saved = ArgumentCaptor.forClass(Image.class);
        org.mockito.Mockito.verify(imageRepository).save(saved.capture());
        assertEquals(saved.getValue().getWidth(), saved.getValue().getHeight());
    }
}
