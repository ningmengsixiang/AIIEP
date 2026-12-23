package org.dromara.focus.job;

import org.dromara.focus.service.GovService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T53 区域指标日聚合任务验证：执行器注册、按租户+全区域写入、同日期重复执行幂等。
 */
@Tag("dev")
@SpringBootTest(properties = "snail-job.enabled=false")
class RegionMetricDailyJobTest {

    @Autowired
    private FocusRegionMetricDailyJobExecutor executor;

    @Autowired
    private GovService govService;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @DisplayName("focusRegionMetricDailyJobExecutor 注册且日聚合幂等")
    void aggregateIsIdempotent() {
        assertNotNull(executor);
        LocalDate d = LocalDate.parse("2026-12-23");
        String ds = d.toString();
        int first = govService.aggregateRegionMetricDaily(d);
        assertTrue(first >= 2, "至少应写入租户行与 000000 汇总行");
        Long count1 = jdbc.queryForObject("select count(*) from focus_region_metric_daily where stat_date=?", Long.class, ds);
        assertEquals(first, count1.intValue());
        assertTrue(jdbc.queryForObject("select count(*) from focus_region_metric_daily where stat_date=? and region_code='000000'", Long.class, ds) == 1L);
        Long sumScreen = jdbc.queryForObject("select coalesce(sum(screen_count),0) from focus_region_metric_daily where stat_date=? and region_code<>'000000'", Long.class, ds);
        Long allScreen = jdbc.queryForObject("select screen_count from focus_region_metric_daily where stat_date=? and region_code='000000'", Long.class, ds);
        Long direct = jdbc.queryForObject("select count(*) from focus_screen_record where del_flag='0' and date(create_time)=?", Long.class, ds);
        assertEquals(direct, allScreen, "汇总行筛查数应等于全库当日口径");
        assertTrue(sumScreen <= allScreen);

        int second = govService.aggregateRegionMetricDaily(d);
        assertEquals(first, second);
        Long count2 = jdbc.queryForObject("select count(*) from focus_region_metric_daily where stat_date=?", Long.class, ds);
        assertEquals(count1, count2, "重复执行不应产生重复行");
    }
}