package org.dromara.focus.controller;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.focus.config.ParentAuthInterceptor;
import org.dromara.focus.service.IFocusScreenService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/** 家长端早期筛查：同意后拍摄、分片上传、分析、报告、视频删除与转介（T35/T36/T37） */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/parent/screen")
public class FocusParentScreenController extends BaseController {

    private final IFocusScreenService screenService;

    @GetMapping("/records")
    public R<List<Map<String, Object>>> records(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @RequestParam Long childId) {
        return R.ok(screenService.listParentRecords(guardianId, childId));
    }

    @PostMapping("/records")
    public R<Map<String, Object>> create(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @RequestBody(required = false) Map<String, Object> body) {
        return R.ok(screenService.createParentRecord(guardianId, body));
    }

    @PostMapping("/records/{id}/video-token")
    public R<Map<String, Object>> videoToken(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable Long id,
        @RequestBody(required = false) Map<String, Object> body) {
        return R.ok(screenService.createVideoToken(guardianId, id, body));
    }

    @PostMapping("/uploads/{jobId}/chunks")
    public R<Map<String, Object>> uploadChunk(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable String jobId,
        @RequestParam int chunkIndex,
        @RequestParam int totalChunks,
        @RequestParam(required = false) String uploadToken,
        @RequestHeader(value = "X-Upload-Token", required = false) String headerToken,
        @RequestPart("file") MultipartFile file) throws Exception {
        String token = uploadToken != null ? uploadToken : headerToken;
        return R.ok(screenService.uploadChunk(guardianId, jobId, chunkIndex, totalChunks, token, file.getBytes()));
    }

    @PostMapping("/records/{id}/submit")
    public R<Map<String, Object>> submit(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable Long id,
        @RequestBody(required = false) Map<String, Object> body) {
        return R.ok(screenService.submit(guardianId, id, body));
    }

    @GetMapping("/records/{id}")
    public R<Map<String, Object>> detail(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable Long id) {
        return R.ok(screenService.detail(guardianId, id));
    }

    @DeleteMapping("/records/{id}/video")
    public R<Map<String, Object>> deleteVideo(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable Long id) {
        return R.ok(screenService.deleteVideo(guardianId, id));
    }

    @GetMapping("/records/{id}/video-url")
    public R<Map<String, Object>> videoUrl(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable Long id) {
        return R.ok(screenService.videoUrl(guardianId, id));
    }

    @PostMapping("/records/{id}/retry")
    public R<Map<String, Object>> retry(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable Long id) {
        return R.ok(screenService.retry(guardianId, id));
    }

    @GetMapping("/records/{id}/referral-orgs")
    public R<List<Map<String, Object>>> referralOrgs(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable Long id) {
        return R.ok(screenService.referralOrgs(guardianId, id));
    }

    @GetMapping("/records/{id}/referrals")
    public R<List<Map<String, Object>>> referrals(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable Long id) {
        return R.ok(screenService.listParentReferrals(guardianId, id));
    }

    @PostMapping("/records/{id}/referrals")
    public R<Map<String, Object>> createReferral(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable Long id,
        @RequestBody(required = false) Map<String, Object> body) {
        return R.ok(screenService.createReferral(guardianId, id, body));
    }

    @PostMapping("/referrals/{referralId}/confirm")
    public R<Map<String, Object>> confirmReferral(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable Long referralId) {
        return R.ok(screenService.confirmReferral(guardianId, referralId));
    }

    @PostMapping("/referrals/{referralId}/reject")
    public R<Map<String, Object>> rejectReferral(
        @RequestAttribute(ParentAuthInterceptor.GUARDIAN_ID_ATTR) Long guardianId,
        @PathVariable Long referralId,
        @RequestBody(required = false) Map<String, Object> body) {
        return R.ok(screenService.rejectReferral(guardianId, referralId, body));
    }
}
