package org.dromara.focus.job;

import lombok.RequiredArgsConstructor;
import org.dromara.focus.service.IFocusScreenService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 筛查分析轮询与视频生命周期清理定时任务（T36） */
@Component
@RequiredArgsConstructor
public class ScreenLifecycleJobs {

    private final IFocusScreenService screenService;

    @Scheduled(fixedDelay = 60_000, initialDelay = 45_000)
    public void pollPendingAnalysis() {
        screenService.pollPendingAnalysis();
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    public void purgeVideos() {
        screenService.purgeVideos();
    }
}
