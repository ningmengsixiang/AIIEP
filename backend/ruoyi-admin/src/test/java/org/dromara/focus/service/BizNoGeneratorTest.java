package org.dromara.focus.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.tenant.helper.TenantHelper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BizNoGenerator 业务编号生成器验证（SDD T05）
 *
 * <p>使用独立测试租户 990001 / 990002（不触碰业务租户数据），每个用例前后清理 focus_number_seq。</p>
 */
@Tag("dev")
@SpringBootTest
@DisplayName("BizNoGenerator 业务编号生成器")
class BizNoGeneratorTest {

    private static final String T1 = "990001";
    private static final String T2 = "990002";

    @Autowired
    private BizNoGenerator bizNoGenerator;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    @AfterEach
    void cleanup() {
        jdbcTemplate.update("delete from focus_number_seq where tenant_id in (?, ?)", T1, T2);
    }

    @Test
    @DisplayName("儿童编号：C-000001 起 6 位，不随月份变化")
    void childNo() {
        String first = TenantHelper.dynamic(T1, bizNoGenerator::nextChildNo);
        String second = TenantHelper.dynamic(T1, bizNoGenerator::nextChildNo);
        assertEquals("C-000001", first);
        assertEquals("C-000002", second);
        Integer val = jdbcTemplate.queryForObject(
            "select current_val from focus_number_seq where tenant_id = ? and prefix = 'C' and period = '0'",
            Integer.class, T1);
        assertEquals(2, val);
    }

    @Test
    @DisplayName("评估编号：yymm 周期，跨月重新从 0001 起算")
    void assessmentNoByMonth() {
        String dec1 = TenantHelper.dynamic(T1, () -> bizNoGenerator.next("AS", LocalDate.of(2026, 12, 31)));
        String dec2 = TenantHelper.dynamic(T1, () -> bizNoGenerator.next("AS", LocalDate.of(2026, 12, 31)));
        String jan = TenantHelper.dynamic(T1, () -> bizNoGenerator.next("AS", LocalDate.of(2027, 1, 1)));
        assertEquals("AS-2612-0001", dec1);
        assertEquals("AS-2612-0002", dec2);
        assertEquals("AS-2701-0001", jan);
        Integer rows = jdbcTemplate.queryForObject(
            "select count(*) from focus_number_seq where tenant_id = ? and prefix = 'AS'", Integer.class, T1);
        assertEquals(2, rows);
    }

    @Test
    @DisplayName("计划编号：IEP / IRP / SJ 各自序列，yy 周期 4 位")
    void planNo() {
        String yy = LocalDate.now().format(DateTimeFormatter.ofPattern("yy"));
        assertEquals("IEP-" + yy + "-0001", TenantHelper.dynamic(T1, () -> bizNoGenerator.nextPlanNo("IEP")));
        assertEquals("IRP-" + yy + "-0001", TenantHelper.dynamic(T1, () -> bizNoGenerator.nextPlanNo("IRP")));
        assertEquals("SJ-" + yy + "-0001", TenantHelper.dynamic(T1, () -> bizNoGenerator.nextPlanNo("SJ")));
        assertEquals("IEP-" + yy + "-0002", TenantHelper.dynamic(T1, () -> bizNoGenerator.nextPlanNo("IEP")));
        assertThrows(ServiceException.class, () -> TenantHelper.dynamic(T1, () -> bizNoGenerator.nextPlanNo("AS")));
        assertThrows(ServiceException.class, () -> TenantHelper.dynamic(T1, () -> bizNoGenerator.nextPlanNo(null)));
    }

    @Test
    @DisplayName("报告编号：yymm 4 位 + 更正版后缀 -C{n}")
    void reportNoAndCorrection() {
        String yymm = LocalDate.now().format(DateTimeFormatter.ofPattern("yyMM"));
        String rp = TenantHelper.dynamic(T1, bizNoGenerator::nextReportNo);
        assertEquals("RP-" + yymm + "-0001", rp);
        assertEquals(rp + "-C1", bizNoGenerator.correctionNo(rp, 1));
        assertThrows(ServiceException.class, () -> bizNoGenerator.correctionNo(rp, 0));
        assertThrows(ServiceException.class, () -> bizNoGenerator.correctionNo(" ", 1));
    }

    @Test
    @DisplayName("其余前缀：SM / CT / GR / RF / MT / RS / ST 均为 yymm-0001 格式且互不串号")
    void otherPrefixes() {
        String yymm = LocalDate.now().format(DateTimeFormatter.ofPattern("yyMM"));
        TenantHelper.dynamic(T1, () -> {
            assertEquals("SM-" + yymm + "-0001", bizNoGenerator.nextStageReviewNo());
            assertEquals("CT-" + yymm + "-0001", bizNoGenerator.nextConsentNo());
            assertEquals("GR-" + yymm + "-0001", bizNoGenerator.nextGrantNo());
            assertEquals("RF-" + yymm + "-0001", bizNoGenerator.nextReferralNo());
            assertEquals("MT-" + yymm + "-0001", bizNoGenerator.nextMeetingNo());
            assertEquals("RS-" + yymm + "-0001", bizNoGenerator.nextRescueNo());
            assertEquals("ST-" + yymm + "-0001", bizNoGenerator.nextSettlementNo());
            return null;
        });
        assertThrows(ServiceException.class, () -> TenantHelper.dynamic(T1, () -> bizNoGenerator.next("XX")));
    }

    @Test
    @DisplayName("租户隔离：不同租户同一前缀各自从 0001 起算")
    void tenantIsolation() {
        assertEquals("C-000001", TenantHelper.dynamic(T1, bizNoGenerator::nextChildNo));
        assertEquals("C-000001", TenantHelper.dynamic(T2, bizNoGenerator::nextChildNo));
        assertEquals("C-000002", TenantHelper.dynamic(T1, bizNoGenerator::nextChildNo));
        Integer rows = jdbcTemplate.queryForObject(
            "select count(*) from focus_number_seq where tenant_id in (?, ?) and prefix = 'C'", Integer.class, T1, T2);
        assertEquals(2, rows);
    }

    @Test
    @DisplayName("并发：16 线程 × 5 次调用不重号、不丢号")
    void concurrentUnique() throws Exception {
        int threads = 16;
        int perThread = 5;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<String> all = Collections.synchronizedList(new ArrayList<>());
        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    start.await();
                    for (int j = 0; j < perThread; j++) {
                        all.add(TenantHelper.dynamic(T1, bizNoGenerator::nextChildNo));
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        start.countDown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(60, TimeUnit.SECONDS));
        assertEquals(threads * perThread, all.size());
        Set<String> unique = new HashSet<>(all);
        assertEquals(threads * perThread, unique.size(), "编号存在重复: " + all);
        assertTrue(unique.contains("C-000001") && unique.contains("C-000080"), "编号未连续覆盖 000001–000080");
        Integer val = jdbcTemplate.queryForObject(
            "select current_val from focus_number_seq where tenant_id = ? and prefix = 'C' and period = '0'",
            Integer.class, T1);
        assertEquals(threads * perThread, val);
    }
}