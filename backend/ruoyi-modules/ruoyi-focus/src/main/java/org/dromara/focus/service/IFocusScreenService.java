package org.dromara.focus.service;

import java.util.List;
import java.util.Map;

/** 早期筛查家长端/管理端/回调/任务服务（F14.1–F14.7 / T35–T37） */
public interface IFocusScreenService {

    List<Map<String, Object>> listParentRecords(Long guardianId, Long childId);

    Map<String, Object> createParentRecord(Long guardianId, Map<String, Object> body);

    Map<String, Object> createVideoToken(Long guardianId, Long recordId, Map<String, Object> body);

    Map<String, Object> uploadChunk(Long guardianId, String jobId, int chunkIndex, int totalChunks, String token, byte[] bytes);

    Map<String, Object> submit(Long guardianId, Long recordId, Map<String, Object> body);

    Map<String, Object> detail(Long guardianId, Long recordId);

    Map<String, Object> deleteVideo(Long guardianId, Long recordId);

    Map<String, Object> videoUrl(Long guardianId, Long recordId);

    Map<String, Object> retry(Long guardianId, Long recordId);

    byte[] readSignedVideo(String token);

    List<Map<String, Object>> referralOrgs(Long guardianId, Long recordId);

    List<Map<String, Object>> listParentReferrals(Long guardianId, Long recordId);

    Map<String, Object> createReferral(Long guardianId, Long recordId, Map<String, Object> body);

    Map<String, Object> confirmReferral(Long guardianId, Long referralId);

    Map<String, Object> rejectReferral(Long guardianId, Long referralId, Map<String, Object> body);

    Map<String, Object> adminRecordDetail(Long recordId);

    Map<String, Object> invalidate(Long recordId, Map<String, Object> body);

    Map<String, Object> adminRetry(Long recordId);

    Map<String, Object> handleCallback(String rawBody, String signature);

    Map<String, Object> pollPendingAnalysis();

    Map<String, Object> purgeVideos();
}
