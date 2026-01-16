package org.example.demo123456.Service.Impl;

import org.apache.http.client.methods.CloseableHttpResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.util.EntityUtils;
import org.example.demo123456.Service.IRepoStatsService;
import org.example.demo123456.Token.TokenManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
@Component
public class GiteeUserRepoStatsService {
    @Autowired
    private GiteeRepoStatsServiceImpl singleRepoStatsService;

    @Autowired
    private TokenManager tokenManager;

    private static final String GITEE_API_ROOT = "https://gitee.com/api/v5/";
    private static final int MAX_PAGE = 2;
    private static final int PER_PAGE = 20;

    public GiteeUserRepoStatsService() {
    }

    public Map<String, Map<String, Integer>> queryUserAllRepoStats(String targetUsername) {
        String targetUser = targetUsername == null ? "" : targetUsername.trim();
        if (targetUser.isEmpty()) {
            System.err.println("错误：目标用户名不能为空！");
            return new HashMap<>();
        }

        Map<String, Map<String, Integer>> allRepoStats = new HashMap<>();
        try {
            List<RepoInfo> repoList = getUserPublicRepos(targetUser);
            if (repoList.isEmpty()) {
                System.out.println("⚠️ 未查询到 " + targetUser + " 的公开仓库");
                return allRepoStats;
            }

            System.out.println("\n✅ 共查询到 " + repoList.size() + " 个公开仓库：");
            for (int i = 0; i < repoList.size(); i++) {
                System.out.println((i + 1) + ". " + repoList.get(i).getFullName());
            }

            System.out.println("\n===== 开始统计每个仓库的贡献数据 =====");
            for (RepoInfo repo : repoList) {
                System.out.println("\n=====================================");
                System.out.println("  正在统计仓库：" + repo.getFullName());
                System.out.println("=====================================");

                // 在查询仓库前获取当前Token
                String currentToken = tokenManager.getCurrentUsingToken(1);
                Map<String, Integer> repoStats = singleRepoStatsService.queryRepoStats(
                        targetUser,
                        repo.getOwner(),
                        repo.getName()
                );

                allRepoStats.put(repo.getFullName(), repoStats);
                printRepoStats(repo.getFullName(), repoStats);
                
                // 仓库完成后检查并切换Token
                tokenManager.checkAndSwitchTokenAfterRepo(1);
            }

        } catch (Exception e) {
            System.err.println("用户仓库统计异常：" + e.getMessage());
            e.printStackTrace();
        }
        return allRepoStats;
    }

    private static class RepoInfo {
        private final String owner;
        private final String name;
        private final String fullName;

        public RepoInfo(String owner, String name, String fullName) {
            this.owner = owner;
            this.name = name;
            this.fullName = fullName;
        }

        public String getOwner() { return owner; }
        public String getName() { return name; }
        public String getFullName() { return fullName; }
    }

    // 分页查询仓库时，实时获取Token
    private List<RepoInfo> getUserPublicRepos(String targetUser) throws IOException {
        List<RepoInfo> repoList = new ArrayList<>();
        int page = 1;

        while (page <= MAX_PAGE) {
            // 关键：每次分页都实时获取当前可用Token
            String currentGiteeToken = tokenManager.getCurrentUsingToken(1);
            String url = String.format(
                    "%susers/%s/repos?page=%d&per_page=%d&access_token=%s&type=owner",
                    GITEE_API_ROOT, targetUser, page, PER_PAGE, currentGiteeToken == null ? "" : currentGiteeToken
            );

            HttpGet request = singleRepoStatsService.createAuthRequest(url);
            try (CloseableHttpResponse response = singleRepoStatsService.httpClient.execute(request)) {
                tokenManager.incrementApiCallCount(1);

                int statusCode = response.getStatusLine().getStatusCode();
                // Token失效时切换并重试
                if (statusCode == 401 || statusCode == 403) {
                    tokenManager.checkAndSwitchTokenAfterRepo(1);
                    continue;
                }
                if (statusCode != 200) break;

                String responseBody = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                JSONArray repos = JSON.parseArray(responseBody);
                if (repos.isEmpty()) break;

                for (int i = 0; i < repos.size(); i++) {
                    JSONObject repoJson = repos.getJSONObject(i);
                    if (repoJson.getBoolean("private")) continue;
                    if (repoJson.getBoolean("fork")) continue;

                    RepoInfo repoInfo = new RepoInfo(
                            repoJson.getJSONObject("owner").getString("login"),
                            repoJson.getString("name"),
                            repoJson.getString("full_name")
                    );
                    repoList.add(repoInfo);
                }
                page++;
            }
        }
        return repoList;
    }

    private void printRepoStats(String repoFullName, Map<String, Integer> stats) {
        System.out.println("\n📈 仓库 " + repoFullName + " 统计结果：");
        System.out.println("1. PR 合并数：" + stats.get("mergedPrCount"));
        System.out.println("2. 代码提交次数：" + stats.get("commitCount"));
        System.out.println("3. 代码新增行数：" + stats.get("addedLines"));
        System.out.println("4. 代码删除行数：" + stats.get("deletedLines"));
        System.out.println("5. 参与他人 PR 评审数：" + stats.get("reviewOthersPrCount"));
        System.out.println("6. 评审意见被采纳数：" + stats.get("reviewApprovedCount"));
        System.out.println("7. 有效发起议题数：\t" + stats.get("validIssueCount"));
        System.out.println("8. 议题被解决数：\t" + stats.get("solvedIssueCount"));
        System.out.println("9. 个人公开仓库星标总数：\t" + stats.get("repoStarTotalCount"));
        System.out.println("10. 星标数 >= 50 且 < 100 的仓库数：\t" + stats.get("mediumStarRepoCount"));
        System.out.println("11. 星标数 >= 100 的仓库数：\t" + stats.get("highStarRepoCount"));
        System.out.println("12. 最常用语言种类数：\t" + stats.get("mostUsedLanguageTypeCount"));
    }

    public void setSingleRepoStatsService(GiteeRepoStatsServiceImpl singleRepoStatsService) {
        this.singleRepoStatsService = singleRepoStatsService;
    }

    public void setTokenManager(TokenManager tokenManager) {
        this.tokenManager = tokenManager;
    }
}