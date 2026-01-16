package org.example.demo123456.test;

import org.example.demo123456.Service.IRepoStatsService;
import org.example.demo123456.Service.Impl.GiteeRepoStatsServiceImpl;
import org.example.demo123456.Token.TokenManager;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class testGiteeyuan {
    public static void main(String[] args) {
        // 配置项（原有代码不变）
        String giteeToken = "";
        String targetUsername = "lfyainr";
        String repoOwner = "renrenio";
        String repoName = "renren-security";

        try {
            System.out.println("===== 初始化 TokenManager & 注入 Gitee Token =====");
            TokenManager tokenManager = new TokenManager();

            // 构建 Gitee Token 列表
            List<String> giteeTokenList = new ArrayList<>();
            giteeTokenList.add(giteeToken);

            // 反射设置 giteeTokenList
            Field giteeTokenListField = ReflectionUtils.findField(TokenManager.class, "giteeTokenList");
            if (giteeTokenListField != null) {
                giteeTokenListField.setAccessible(true);
                ReflectionUtils.setField(giteeTokenListField, tokenManager, giteeTokenList);
            }

            // ========== 新增：反射设置阈值，解决阈值为0的问题 ==========
            Field switchThresholdField = ReflectionUtils.findField(TokenManager.class, "tokenSwitchThreshold");
            if (switchThresholdField != null) {
                switchThresholdField.setAccessible(true);
                ReflectionUtils.setField(switchThresholdField, tokenManager, 100);
            }

            Field pauseThresholdField = ReflectionUtils.findField(TokenManager.class, "tokenPauseThreshold");
            if (pauseThresholdField != null) {
                pauseThresholdField.setAccessible(true);
                ReflectionUtils.setField(pauseThresholdField, tokenManager, 4000);
            }
            // ===========================================================

            // 手动调用 init 方法
            tokenManager.init();

            // 后续 Spring 容器初始化、统计查询、结果打印等代码不变...
            AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
            context.getBeanFactory().registerSingleton("tokenManager", tokenManager);
            context.register(GiteeRepoStatsServiceImpl.class);
            context.refresh();

            GiteeRepoStatsServiceImpl statsService = context.getBean(GiteeRepoStatsServiceImpl.class);
            IRepoStatsService statsServiceInterface = statsService;

            System.out.println("\n===== 开始执行统计查询 =====");
            System.out.println(String.format("统计参数：目标用户=%s，仓库=%s/%s",
                    targetUsername, repoOwner, repoName));
            long startTime = System.currentTimeMillis();
            Map<String, Integer> statsResult = statsServiceInterface.queryRepoStats(targetUsername, repoOwner, repoName);
            long endTime = System.currentTimeMillis();

            // 打印结果（原有代码不变）
            System.out.println("\n=====================================");
            System.out.println("            📊 最终统计结果           ");
            System.out.println("=====================================");
            System.out.println("📈 执行耗时：" + String.format("%.2f", (endTime - startTime) / 1000.0) + " 秒");
            System.out.println("🔑 使用Token：" + (giteeToken.length() > 10 ? giteeToken.substring(0, 10) + "****" : "无"));
            System.out.println("👤 统计用户：" + targetUsername);
            System.out.println("🏠 统计仓库：" + repoOwner + "/" + repoName);
            System.out.println("-------------------------------------");
            System.out.println("1. PR 合并数：\t\t" + statsResult.get("mergedPrCount"));
            System.out.println("2. 代码提交次数：\t" + statsResult.get("commitCount"));
            System.out.println("3. 代码新增行数：\t" + statsResult.get("addedLines"));
            System.out.println("4. 代码删除行数：\t" + statsResult.get("deletedLines"));
            System.out.println("5. 参与他人 PR 评审数：\t" + statsResult.get("reviewOthersPrCount"));
            System.out.println("6. 评审意见被采纳数：\t" + statsResult.get("reviewApprovedCount"));
            System.out.println("7. 有效发起议题数：\t" + statsResult.get("validIssueCount"));
            System.out.println("8. 议题被解决数：\t" + statsResult.get("solvedIssueCount"));
            System.out.println("9. 个人公开仓库星标总数：\t" + statsResult.get("repoStarTotalCount"));
            System.out.println("10. 星标数 >= 50 且 < 100 的仓库数：\t" + statsResult.get("mediumStarRepoCount"));
            System.out.println("11. 星标数 >= 100 的仓库数：\t" + statsResult.get("highStarRepoCount"));
            System.out.println("12. 最常用语言种类数：\t" + statsResult.get("mostUsedLanguageTypeCount"));
            System.out.println("=====================================");

            context.close();
        } catch (Exception e) {
            // 异常处理（原有代码不变）
            System.err.println("\n=====================================");
            System.err.println("            ❌ 测试执行失败           ");
            System.err.println("=====================================");
            System.err.println("错误原因：" + e.getMessage());
            System.err.println("-------------------------------------");
            System.err.println("异常详情：");
            e.printStackTrace();
            System.err.println("\n===== 💡 常见解决方案 =====");
            if (e.getMessage().contains("401") || e.getMessage().contains("Token")) {
                System.err.println("1. Token错误：请检查Token是否有效，是否包含repo权限");
                System.err.println("2. 确认Gitee Token已正确注入TokenManager的giteeTokenList字段");
            } else if (e.getMessage().contains("404")) {
                System.err.println("2. 404错误：请检查仓库所有者/仓库名是否正确，或该仓库是否公开");
            } else if (e.getMessage().contains("connect timed out")) {
                System.err.println("3. 网络超时：请检查网络连接，或增大请求间隔时间");
            } else if (e.getMessage().contains("No qualifying bean")) {
                System.err.println("4. Spring容器错误：请确认TokenManager和GiteeRepoStatsServiceImpl已正确注册");
            } else if (e.getMessage().contains("field")) {
                System.err.println("5. 反射错误：请确认TokenManager类中存在对应的私有字段");
            }
        }
    }
}

