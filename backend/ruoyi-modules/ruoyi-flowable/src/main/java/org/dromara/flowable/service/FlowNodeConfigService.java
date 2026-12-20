package org.dromara.flowable.service;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import javax.xml.parsers.DocumentBuilderFactory;

import org.flowable.engine.RepositoryService;
import org.flowable.engine.repository.ProcessDefinition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.flowable.dto.FlowNodeConfigDto;

/**
 * 流程节点配置:解析部署 BPMN 中用户任务的 flowable:taskButtons / flowable:nodeTabs 属性
 * - 配置随流程定义部署固化,按 processDefinitionId(版本级)缓存
 * - 未配置节点默认开放 同意 / 驳回
 */
@Service
public class FlowNodeConfigService
{
    private static final Logger log = LoggerFactory.getLogger(FlowNodeConfigService.class);

    /** flowable 扩展属性命名空间(部署 XML 中的任意前缀均归一到此处) */
    private static final String FLOWABLE_NS = "http://flowable.org/bpmn";

    /** 支持配置的操作按钮 */
    private static final Set<String> ACTION_KEYS = Set.of("approve", "reject", "transfer", "delegate", "addSign", "removeSign");

    /** 支持的驳回策略 */
    private static final Set<String> REJECT_STRATEGIES = Set.of("any", "previous", "initiator");

    private final Map<String, Map<String, FlowNodeConfigDto>> cache = new ConcurrentHashMap<>();

    @Autowired
    private RepositoryService repositoryService;

    /** 节点开放的操作按钮 */
    public List<String> allowedActions(String processDefinitionId, String taskDefinitionKey)
    {
        return nodeConfig(processDefinitionId, taskDefinitionKey).getButtons();
    }

    /** 节点驳回策略:any 任意历史节点 / previous 上一节点 / initiator 发起人 */
    public String rejectStrategy(String processDefinitionId, String taskDefinitionKey)
    {
        return nodeConfig(processDefinitionId, taskDefinitionKey).getRejectStrategy();
    }

    /** 获取节点配置(未配置节点返回默认按钮) */
    public FlowNodeConfigDto nodeConfig(String processDefinitionId, String taskDefinitionKey)
    {
        FlowNodeConfigDto config = nodes(processDefinitionId).get(taskDefinitionKey);
        if (config != null)
        {
            return config;
        }
        FlowNodeConfigDto fallback = new FlowNodeConfigDto();
        fallback.setButtons(FlowNodeConfigDto.DEFAULT_BUTTONS);
        return fallback;
    }

    /** 节点业务页签(按角色过滤:空 roles 全员可见;管理员全部可见) */
    public List<FlowNodeConfigDto.Tab> visibleTabs(String processDefinitionId, String taskDefinitionKey,
            Set<String> roleKeys, boolean admin)
    {
        List<FlowNodeConfigDto.Tab> tabs = nodeConfig(processDefinitionId, taskDefinitionKey).getTabs();
        return tabs.stream().filter(tab -> admin
                || tab.getRoles() == null || tab.getRoles().isEmpty()
                || tab.getRoles().stream().anyMatch(roleKeys::contains))
                .collect(Collectors.toList());
    }

    /** 全部节点的业务页签(管理员全量可见,调用方负责只读处理) */
    public List<FlowNodeConfigDto.Tab> allTabs(String processDefinitionId)
    {
        return nodes(processDefinitionId).values().stream()
                .flatMap(config -> config.getTabs().stream())
                .collect(Collectors.toList());
    }

    private Map<String, FlowNodeConfigDto> nodes(String processDefinitionId)
    {
        if (StringUtils.isEmpty(processDefinitionId))
        {
            return Map.of();
        }
        return cache.computeIfAbsent(processDefinitionId, this::parseDeployment);
    }

    /** 从部署资源解析全部用户任务节点配置 */
    private Map<String, FlowNodeConfigDto> parseDeployment(String processDefinitionId)
    {
        ProcessDefinition definition = repositoryService.createProcessDefinitionQuery()
                .processDefinitionId(processDefinitionId).singleResult();
        if (definition == null)
        {
            return Map.of();
        }
        String deploymentId = definition.getDeploymentId();
        String resourceName = repositoryService.getDeploymentResourceNames(deploymentId).stream()
                .filter(name -> name.endsWith(".bpmn20.xml") || name.endsWith(".bpmn"))
                .findFirst().orElse(null);
        if (resourceName == null)
        {
            return Map.of();
        }
        try (InputStream in = repositoryService.getResourceAsStream(deploymentId, resourceName))
        {
            return parseXml(in);
        }
        catch (Exception e)
        {
            log.warn("解析流程节点配置失败: {} ({})", processDefinitionId, resourceName, e);
            return Map.of();
        }
    }

    private Map<String, FlowNodeConfigDto> parseXml(InputStream in) throws Exception
    {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        Document document = factory.newDocumentBuilder().parse(in);
        NodeList userTasks = document.getElementsByTagNameNS("*", "userTask");
        Map<String, FlowNodeConfigDto> nodes = new HashMap<>();
        for (int i = 0; i < userTasks.getLength(); i++)
        {
            Element task = (Element) userTasks.item(i);
            String taskKey = task.getAttribute("id");
            if (StringUtils.isEmpty(taskKey))
            {
                continue;
            }
            FlowNodeConfigDto config = new FlowNodeConfigDto();
            config.setButtons(parseButtons(task.getAttributeNS(FLOWABLE_NS, "taskButtons")));
            config.setRejectStrategy(parseRejectStrategy(task.getAttributeNS(FLOWABLE_NS, "rejectStrategy")));
            config.setTabs(parseTabs(task.getAttributeNS(FLOWABLE_NS, "nodeTabs")));
            nodes.put(taskKey, config);
        }
        return nodes;
    }

    private List<String> parseButtons(String raw)
    {
        if (StringUtils.isEmpty(raw))
        {
            return FlowNodeConfigDto.DEFAULT_BUTTONS;
        }
        List<String> buttons = Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(ACTION_KEYS::contains)
                .distinct()
                .collect(Collectors.toList());
        return buttons.isEmpty() ? FlowNodeConfigDto.DEFAULT_BUTTONS : buttons;
    }

    private String parseRejectStrategy(String raw)
    {
        String strategy = StringUtils.isEmpty(raw) ? null : raw.trim();
        return strategy != null && REJECT_STRATEGIES.contains(strategy) ? strategy : "any";
    }

    private List<FlowNodeConfigDto.Tab> parseTabs(String raw)
    {
        if (StringUtils.isEmpty(raw))
        {
            return new ArrayList<>();
        }
        try
        {
            List<FlowNodeConfigDto.Tab> tabs = JsonUtils.parseArray(raw, FlowNodeConfigDto.Tab.class);
            if (tabs == null)
            {
                return new ArrayList<>();
            }
            return tabs.stream().filter(tab -> tab != null && StringUtils.isNotEmpty(tab.getKey()))
                    .collect(Collectors.toList());
        }
        catch (Exception e)
        {
            log.warn("节点页签配置解析失败: {}", raw);
            return new ArrayList<>();
        }
    }
}
