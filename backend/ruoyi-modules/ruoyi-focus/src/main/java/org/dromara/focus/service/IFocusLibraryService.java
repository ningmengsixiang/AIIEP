package org.dromara.focus.service;

import org.dromara.focus.domain.FocusSubject;
import org.dromara.focus.domain.FocusTrainTool;

import java.util.List;

/**
 * 训练科目库 / 训练工具库配置服务
 *
 * @author aiep-focus
 */
public interface IFocusLibraryService {

    List<FocusSubject> querySubjectList(String keyword, String status);

    Long addSubject(FocusSubject entity);

    void editSubject(FocusSubject entity);

    void changeSubjectStatus(Long id, String status);

    List<FocusTrainTool> queryToolList(String keyword, String status, String subjectCode);

    Long addTool(FocusTrainTool entity);

    void editTool(FocusTrainTool entity);

    void changeToolStatus(Long id, String status);
}
