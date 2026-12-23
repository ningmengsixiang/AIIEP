package org.dromara.focus.service;

import java.util.Map;

/** 家长端知情同意签署与单项撤回（F14.1 / F17.8 / T35 / T51） */
public interface IFocusParentConsentService {
    Map<String, Object> sign(Long guardianId, Long childId, Map<String, Object> body);
    Map<String, Object> withdraw(Long guardianId, Long consentId, Map<String, Object> body);
}
