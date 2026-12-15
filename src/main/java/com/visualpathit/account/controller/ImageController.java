package com.visualpathit.account.controller;

import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.context.request.WebRequest;

import com.visualpathit.account.model.Image;
import com.visualpathit.account.service.ImageService;

/**
 * Serves pictures from MySQL. An image never changes after upload (a new upload gets a new
 * id), so browsers may cache it for a year and revalidate with the ETag.
 */
@Controller
public class ImageController {

    private static final int ONE_YEAR_DAYS = 365;

    @Autowired
    private ImageService imageService;

    @GetMapping("/img/{id}")
    public ResponseEntity<byte[]> image(@PathVariable("id") final long id, final WebRequest request) {
        String etag = "\"img-" + id + "\"";
        if (request.checkNotModified(etag)) {
            return null; // 304 Not Modified
        }
        Image image = imageService.find(id);
        if (image == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.getContentType()))
                .cacheControl(CacheControl.maxAge(ONE_YEAR_DAYS, TimeUnit.DAYS).cachePrivate().immutable())
                .eTag(etag)
                .body(image.getData());
    }
}
