package org.example.demo123456.controller;

import jakarta.annotation.Resource;
import org.example.demo123456.Service.UserContributionService;
import org.example.demo123456.Vo.RepoContributionVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;


/**
 * 用户贡献数据查询 Controller
 */
@RestController
@RequestMapping("/api/user/contribution")
public class UserContributionController {

    private static final Logger logger = LoggerFactory.getLogger(UserContributionController.class);

    @Resource
    private UserContributionService userContributionService;

    @GetMapping("/repo/list")
    public Map<String, Object> queryLatestRepoList(
            @RequestParam(value = "username", required = true) String username,
            @RequestParam(value = "platformType", required = true) Integer platformType
    ) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<RepoContributionVO> repoContributionList = userContributionService.getLatestRepoList(username, platformType);

            // 关键验证1：打印列表长度
            logger.info("MyBatis查询到的仓库数据长度：{}", repoContributionList == null ? 0 : repoContributionList.size());

            // 关键验证2：打印所有数据
            if (repoContributionList != null && !repoContributionList.isEmpty()) {
                for (int i = 0; i < repoContributionList.size(); i++) {
                    RepoContributionVO vo = repoContributionList.get(i);
                    logger.info("第{}条数据：{}", i+1, vo.toString());
                }
            }

            if (repoContributionList != null && !repoContributionList.isEmpty()) {
                result.put("code", 200);
                result.put("msg", "查询成功");
                result.put("data", repoContributionList);
                result.put("repoCount", repoContributionList.size());
            } else {
                result.put("code", 200);
                result.put("msg", "未查询到该用户对应平台的仓库数据");
                result.put("data", null);
                result.put("repoCount", 0);
            }
        } catch (Exception e) {
            logger.error("查询仓库数据失败", e);
            result.put("code", 500);
            result.put("msg", "查询失败：" + e.getMessage());
            result.put("data", null);
            result.put("repoCount", 0);
        }
        return result;
    }

    /**
     * 根据用户名+仓库名+平台类型查询单个仓库的最新贡献详情
     * 接口路径：/api/user/contribution/repo/detail
     */
    @GetMapping("/repo/detail")
    public Map<String, Object> queryLatestRepoDetail(
            @RequestParam(value = "username", required = true) String username,
            @RequestParam(value = "repoName", required = true) String repoName,
            @RequestParam(value = "platformType", required = true) Integer platformType
    ) {
        Map<String, Object> result = new HashMap<>();
        try {
            // 打印查询条件，方便日志排查
            logger.info("开始查询：用户名{}、仓库名{}、平台类型{}的仓库详情", username, repoName, platformType);

            // 调用Service方法查询单个仓库详情
            RepoContributionVO repoContributionVO = userContributionService.getLatestRepoDetail(username, repoName, platformType);

            // 打印查询结果
            logger.info("仓库详情查询结果：{}", repoContributionVO == null ? "无数据" : repoContributionVO.toString());

            // 封装返回结果
            if (repoContributionVO != null) {
                result.put("code", 200);
                result.put("msg", "查询成功");
                result.put("data", repoContributionVO); // 返回单个仓库对象
                result.put("repoCount", 1); // 单个仓库，计数为1
            } else {
                result.put("code", 200);
                result.put("msg", "未查询到该用户对应仓库的贡献数据");
                result.put("data", null);
                result.put("repoCount", 0);
            }
        } catch (Exception e) {
            logger.error("查询仓库详情失败", e);
            result.put("code", 500);
            result.put("msg", "查询失败：" + e.getMessage());
            result.put("data", null);
            result.put("repoCount", 0);
        }
        return result;
    }
}