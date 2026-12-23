package org.dromara.focus.controller;

import lombok.RequiredArgsConstructor;
import org.dromara.focus.service.IFocusScreenService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** 筛查视频签名 URL 访问（5 分钟有效；删除后 404；访问写审计）（T35） */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/parent/screen-video")
public class FocusScreenVideoController {

    private final IFocusScreenService screenService;

    @GetMapping("/{token}")
    public ResponseEntity<byte[]> play(@PathVariable String token) {
        byte[] bytes = screenService.readSignedVideo(token);
        if (bytes == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("video/mp4"));
        headers.set(HttpHeaders.ACCEPT_RANGES, "bytes");
        headers.setCacheControl("no-store");
        return new ResponseEntity<>(bytes, headers, HttpStatus.OK);
    }
}
