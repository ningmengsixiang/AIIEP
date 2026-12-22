package org.dromara.focus.mapper;

import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.focus.domain.FocusFamilyBinding;

/**
 * 家长-儿童绑定 Mapper（跨租户表，需显式条件）
 *
 * @author aiep-focus
 */
public interface FocusFamilyBindingMapper extends BaseMapperPlus<FocusFamilyBinding, FocusFamilyBinding> {
}