package org.example.demo123456.Service.Impl;


import org.example.demo123456.Service.IRepoStatsService;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.example.demo123456.Token.TokenManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class GiteeRepoStatsServiceImpl implements IRepoStatsService {
    private static final String GITEE_API_ROOT = "https://gitee.com/api/v5/";
    // HTTP客户端，用于发起API请求
    protected final CloseableHttpClient httpClient;
    // Token管理器，用于处理API访问令牌
    @Autowired
    private TokenManager tokenManager;
    // 请求间隔时间（毫秒），避免请求过于频繁
    private static final long REQUEST_INTERVAL = 1000;
    // 统计API请求总次数的原子计数器
    private final AtomicInteger totalRequestCount = new AtomicInteger(0);
    // 分页查询的最大页数
    private static final int MAX_PAGE = 2;
    // 每页返回的数据条数
    private static final int PER_PAGE = 20;
    // 进度显示的阈值，每请求指定次数后显示进度
    private static final int PROGRESS_THRESHOLD = 10;
    // 构造函数，初始化HTTP客户端
    public GiteeRepoStatsServiceImpl() {
        this.httpClient = HttpClients.createDefault();
    }

    @Override
    public Map<String, Integer> queryRepoStats(String targetUsername, String repoOwner, String repoName) {
        System.out.println("===== 开始查询 Gitee 统计（预计耗时1-5分钟） =====");
        String targetUser = targetUsername == null ? "" : targetUsername.trim();
        String owner = repoOwner == null ? "" : repoOwner.trim();
        String repo = repoName == null ? "" : repoName.trim();
        if (targetUser.isEmpty() || owner.isEmpty() || repo.isEmpty()) {
            System.err.println("错误：目标用户名/仓库所有者/仓库名不能为空！");
            return getEmptyResult();
        }

        try {
            validateToken();
        } catch (Exception e) {
            System.err.println("Token 验证警告（公开仓库可忽略）：" + e.getMessage());
        }

        Map<String, Integer> result = new HashMap<>();
        try {
            System.out.println("\n[1/7] 正在查询 PR 合并数...");
            int mergedPrCount = getMergedPrCount(owner, repo, targetUser);

            System.out.println("\n[2/7] 正在查询代码提交次数...");
            int commitCount = getCommitCount(owner, repo, targetUser);

            System.out.println("\n[3/7] 正在查询代码增删行数（耗时稍长）...");
            Map<String, Integer> codeLineStats = getCodeLineStats(owner, repo, targetUser);
            int addedLines = codeLineStats.getOrDefault("addedLines", 0);
            int deletedLines = codeLineStats.getOrDefault("deletedLines", 0);

            System.out.println("\n[4/7] 正在查询参与他人评审数...");
            Map<String, Integer> reviewStats = getReviewStats(owner, repo, targetUser);
            int reviewOthersPrCount = reviewStats.getOrDefault("reviewOthersPrCount", 0);
            int reviewApprovedCount = reviewStats.getOrDefault("reviewApprovedCount", 0);

            System.out.println("\n[5/7] 正在查询有效发起议题数...");
            Map<String, Integer> issueStats = getIssueStats(owner, repo, targetUser);
            int validIssueCount = issueStats.get("validIssueCount");
            int solvedIssueCount = issueStats.get("solvedIssueCount");

            System.out.println("\n[6/7] 正在查询个人公开仓库星标统计...");
            Map<String, Integer> starStats = getUserRepoStarStats(targetUser);
            int repoStarTotalCount = starStats.get("totalStars");
            int mediumStarRepoCount = starStats.get("mediumStarRepoCount");
            int highStarRepoCount = starStats.get("highStarRepoCount");

            System.out.println("\n[7/7] 正在查询最常用语言种类数...");
            int mostUsedLanguageTypeCount = getMostUsedLanguageTypeCount(targetUser);

            result.put("mergedPrCount", mergedPrCount);
            result.put("commitCount", commitCount);
            result.put("addedLines", addedLines);
            result.put("deletedLines", deletedLines);
            result.put("reviewOthersPrCount", reviewOthersPrCount);
            result.put("reviewApprovedCount", reviewApprovedCount);
            result.put("validIssueCount", validIssueCount);
            result.put("solvedIssueCount", solvedIssueCount);
            result.put("repoStarTotalCount", repoStarTotalCount);
            result.put("mediumStarRepoCount", mediumStarRepoCount);
            result.put("highStarRepoCount", highStarRepoCount);
            result.put("mostUsedLanguageTypeCount", mostUsedLanguageTypeCount);

            System.out.println("\n===== 📝 查询完成统计 =====");
            System.out.println("累计发起 Gitee API 请求数：" + totalRequestCount.get());

        } catch (Exception e) {
            System.err.println("\n查询异常：" + e.getMessage());
            e.printStackTrace();
            result = getEmptyResult();
        }
        return result;
    }

    private Map<String, Integer> getEmptyResult() {
        Map<String, Integer> emptyResult = new HashMap<>();
        emptyResult.put("mergedPrCount", 0);
        emptyResult.put("commitCount", 0);
        emptyResult.put("addedLines", 0);
        emptyResult.put("deletedLines", 0);
        emptyResult.put("reviewOthersPrCount", 0);
        emptyResult.put("reviewApprovedCount", 0);
        emptyResult.put("contributedRepoCount", 0);
        emptyResult.put("validIssueCount", 0);
        emptyResult.put("solvedIssueCount", 0);
        emptyResult.put("repoStarTotalCount", 0);
        emptyResult.put("mediumStarRepoCount", 0);
        emptyResult.put("highStarRepoCount", 0);
        emptyResult.put("mostUsedLanguageTypeCount", 0);
        return emptyResult;
    }

    @Override
    public String getPlatform() {
        return "gitee";
    }

    private void printRequestProgress() {
        int count = totalRequestCount.get();
        if (count % PROGRESS_THRESHOLD == 0) {
            System.out.println(String.format("🔄 已调用 API %d 次（当前进度：%d/%d）",
                    count, count, MAX_PAGE * PER_PAGE * 5));
        }
    }

    private void validateToken() throws IOException {
        // 实时获取当前可用Token（每次验证都刷新）
        String currentToken = tokenManager.getCurrentUsingToken(1);
        if (currentToken == null || currentToken.trim().isEmpty()) {
            System.err.println("警告：无有效 Gitee Token，将尝试匿名请求（部分接口可能受限）");
            return;
        }
        String url = GITEE_API_ROOT + "user?access_token=" + currentToken;
        HttpGet request = createAuthRequest(url);
        try (CloseableHttpResponse response = httpClient.execute(request)) {
            totalRequestCount.incrementAndGet();
            tokenManager.incrementApiCallCount(1);
            printRequestProgress();
            int statusCode = response.getStatusLine().getStatusCode();
            if (statusCode != 200) {
                // 验证失败时，立即触发Token切换
                tokenManager.checkAndSwitchTokenAfterRepo(1);
                throw new RuntimeException("Token 校验失败，响应码：" + statusCode);
            }
            System.out.println("✅ Token 验证通过");
        }
    }

    // 1：分页请求中，每次循环都实时获取Token
    private int getMergedPrCount(String owner, String repo, String targetUser) throws IOException {
        int total = 0;
        int page = 1;
        while (page <= MAX_PAGE) {
            // 关键：每次分页请求前，实时获取当前可用Token
            String currentToken = tokenManager.getCurrentUsingToken(1);
            String url = String.format(
/*- `%s` - 用于格式化字符串（String）类型的数据
- `%d` - 用于格式化十进制整数（decimal integer）类型的数据*/
                    "%srepos/%s/%s/pulls?state=merged&page=%d&per_page=%d&access_token=%s",
                    GITEE_API_ROOT, owner, repo, page, PER_PAGE, currentToken == null ? "" : currentToken
            );
            HttpGet request = createAuthRequest(url);
            try (CloseableHttpResponse response = httpClient.execute(request)) {
                totalRequestCount.incrementAndGet();
                tokenManager.incrementApiCallCount(1);
                printRequestProgress();
                int statusCode = response.getStatusLine().getStatusCode();

                if (statusCode == 404) {
                    break;
                }
                // Token失效（401/403）时，切换Token并重试当前页
                if (statusCode == 401 || statusCode == 403) {
                    tokenManager.checkAndSwitchTokenAfterRepo(1);
                    continue; // 重试当前页，不递增page
                }
                if (statusCode != 200) {
                    break;
                }

                String responseBody = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                JSONArray prs = JSON.parseArray(responseBody);
                if (prs.isEmpty()) break;

                for (int i = 0; i < prs.size(); i++) {
                    JSONObject pr = prs.getJSONObject(i);
                    JSONObject user = pr.getJSONObject("user");
                    if (user != null && targetUser.equals(user.getString("login"))) {
                        total++;
                    }
                }
                page++;
            }
        }
        return total;
    }

    // 修改点2：提交次数查询，实时获取Token+失效切换
    private int getCommitCount(String owner, String repo, String targetUser) throws IOException {
        int total = 0;
        int page = 1;
        while (page <= MAX_PAGE) {
            // 关键：实时获取当前Token
            String currentToken = tokenManager.getCurrentUsingToken(1);
            String url = String.format(
                    "%srepos/%s/%s/commits?page=%d&per_page=%d&access_token=%s",
                    GITEE_API_ROOT, owner, repo, page, PER_PAGE, currentToken == null ? "" : currentToken
            );
            HttpGet request = createAuthRequest(url);
            try (CloseableHttpResponse response = httpClient.execute(request)) {
                totalRequestCount.incrementAndGet();
                tokenManager.incrementApiCallCount(1);
                printRequestProgress();
                int statusCode = response.getStatusLine().getStatusCode();

                if (statusCode == 401 || statusCode == 403) {
                    tokenManager.checkAndSwitchTokenAfterRepo(1);
                    continue;
                }
                if (statusCode != 200) break;

                String responseBody = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                JSONArray commits = JSON.parseArray(responseBody);
                if (commits.isEmpty()) break;

                for (int i = 0; i < commits.size(); i++) {
                    JSONObject commit = commits.getJSONObject(i);
                    JSONObject author = commit.getJSONObject("author");
                    if (author != null && targetUser.equals(author.getString("login"))) {
                        total++;
                        continue;
                    }
                    JSONObject commitDetail = commit.getJSONObject("commit");
                    if (commitDetail != null) {
                        JSONObject commitAuthor = commitDetail.getJSONObject("author");
                        if (commitAuthor != null) {
                            String authorName = commitAuthor.getString("name");
                            String authorEmail = commitAuthor.getString("email");
                            if (targetUser.equals(authorName) || (authorEmail != null && authorEmail.contains(targetUser))) {
                                total++;
                            }
                        }
                    }
                }
                page++;
            }
        }
        return total;
    }

    // 修改点3：代码行数统计，实时获取Token+失效切换
    private Map<String, Integer> getCodeLineStats(String owner, String repo, String targetUser) throws IOException {
        Map<String, Integer> result = new HashMap<>();
        result.put("addedLines", 0);
        result.put("deletedLines", 0);

        int page = 1;
        int commitCount = 0;
        while (page <= MAX_PAGE && commitCount < PER_PAGE) {
            String currentToken = tokenManager.getCurrentUsingToken(1);
            String listUrl = String.format(
                    "%srepos/%s/%s/commits?page=%d&per_page=%d&access_token=%s",
                    GITEE_API_ROOT, owner, repo, page, PER_PAGE, currentToken == null ? "" : currentToken
            );
            HttpGet listRequest = createAuthRequest(listUrl);
            JSONArray commits = new JSONArray();
            try (CloseableHttpResponse listResponse = httpClient.execute(listRequest)) {
                totalRequestCount.incrementAndGet();
                tokenManager.incrementApiCallCount(1);
                printRequestProgress();
                int statusCode = listResponse.getStatusLine().getStatusCode();

                if (statusCode == 401 || statusCode == 403) {
                    tokenManager.checkAndSwitchTokenAfterRepo(1);
                    continue;
                }
                if (statusCode != 200) break;
                String listBody = EntityUtils.toString(listResponse.getEntity(), StandardCharsets.UTF_8);
                commits = JSON.parseArray(listBody);
                if (commits.isEmpty()) break;
            }

            for (int i = 0; i < commits.size() && commitCount < PER_PAGE; i++) {
                commitCount++;
                JSONObject commit = commits.getJSONObject(i);
                JSONObject author = commit.getJSONObject("author");
                if (author == null || !targetUser.equals(author.getString("login"))) {
                    continue;
                }

                String sha = commit.getString("sha");
                if (sha == null || sha.isEmpty()) continue;

                currentToken = tokenManager.getCurrentUsingToken(1);
                String shaUrl = String.format(
                        "%srepos/%s/%s/commits/%s?access_token=%s",
                        GITEE_API_ROOT, owner, repo, sha, currentToken == null ? "" : currentToken
                );
                HttpGet shaRequest = createAuthRequest(shaUrl);
                try (CloseableHttpResponse shaResponse = httpClient.execute(shaRequest)) {
                    totalRequestCount.incrementAndGet();
                    tokenManager.incrementApiCallCount(1);
                    printRequestProgress();
                    int statusCode = shaResponse.getStatusLine().getStatusCode();

                    if (statusCode == 401 || statusCode == 403) {
                        tokenManager.checkAndSwitchTokenAfterRepo(1);
                        continue;
                    }
                    if (statusCode != 200) continue;

                    String shaBody = EntityUtils.toString(shaResponse.getEntity(), StandardCharsets.UTF_8);
                    JSONObject commitDetail = JSON.parseObject(shaBody);
                    JSONObject stats = commitDetail.getJSONObject("stats");
                    if (stats == null) continue;

                    int additions = stats.getInteger("additions") != null ? stats.getInteger("additions") : 0;
                    int deletions = stats.getInteger("deletions") != null ? stats.getInteger("deletions") : 0;
                    result.put("addedLines", result.get("addedLines") + additions);
                    result.put("deletedLines", result.get("deletedLines") + deletions);
                }
            }
            page++;
        }
        return result;
    }




    /**
     * 获取代码评审统计信息
     * 查询目标用户在指定仓库中参与的他人PR评审情况
     * 
     * @param owner 仓库所有者
     * @param repo 仓库名称
     * @param targetUser 目标用户名
     * @return 包含评审统计结果的Map，键包括"reviewOthersPrCount"(参与他人PR评审数)和"reviewApprovedCount"(评审意见被采纳数)
     * @throws IOException 当API请求发生异常时抛出
     */
    private Map<String, Integer> getReviewStats(String owner, String repo, String targetUser) throws IOException {
        Map<String, Integer> result = new HashMap<>();
        result.put("reviewOthersPrCount", 0);
        result.put("reviewApprovedCount", 0);

        int page = 1;
        int prCount = 0;
        while (page <= MAX_PAGE && prCount < PER_PAGE) {
            String currentToken = tokenManager.getCurrentUsingToken(1);
            String prListUrl = String.format(
                    "%srepos/%s/%s/pulls?state=all&page=%d&per_page=%d&access_token=%s",
                    GITEE_API_ROOT, owner, repo, page, PER_PAGE, currentToken == null ? "" : currentToken
            );
            HttpGet prRequest = createAuthRequest(prListUrl);
            try (CloseableHttpResponse prResponse = httpClient.execute(prRequest)) {
                totalRequestCount.incrementAndGet();
                tokenManager.incrementApiCallCount(1);
                printRequestProgress();
                int statusCode = prResponse.getStatusLine().getStatusCode();

                if (statusCode == 404) {
                    break;
                }
                if (statusCode == 401 || statusCode == 403) {
                    tokenManager.checkAndSwitchTokenAfterRepo(1);
                    page++;
                    continue;
                }
                if (statusCode != 200) {
                    page++;
                    continue;
                }

                String prBody = EntityUtils.toString(prResponse.getEntity(), StandardCharsets.UTF_8);
                JSONArray prs = JSON.parseArray(prBody);
                if (prs.isEmpty()) break;

                for (int i = 0; i < prs.size() && prCount < PER_PAGE; i++) {
                    prCount++;
                    JSONObject pr = prs.getJSONObject(i);
                    JSONObject prCreator = pr.getJSONObject("user");
                    if (prCreator == null) continue;

                    String prCreatorLogin = prCreator.getString("login");
                    int prNumber = pr.getInteger("number");

                    if (targetUser.equals(prCreatorLogin)) {
                        System.out.println("跳过：PR #" + prNumber + " 是目标用户自己创建的");
                        continue;
                    }

                    String currentTokenComment = tokenManager.getCurrentUsingToken(1);
                    String commentUrl = String.format(
                            "%srepos/%s/%s/pulls/%d/comments?access_token=%s",
                            GITEE_API_ROOT, owner, repo, prNumber, currentTokenComment == null ? "" : currentTokenComment
                    );
                    HttpGet commentRequest = createAuthRequest(commentUrl);
                    try (CloseableHttpResponse commentResponse = httpClient.execute(commentRequest)) {
                        totalRequestCount.incrementAndGet();
                        tokenManager.incrementApiCallCount(1);
                        printRequestProgress();
                        int commentStatusCode = commentResponse.getStatusLine().getStatusCode();

                        if (commentStatusCode == 401 || commentStatusCode == 403) {
                            tokenManager.checkAndSwitchTokenAfterRepo(1);
                            continue;
                        }
                        if (commentStatusCode != 200) {
                            continue;
                        }

                        String commentBody = EntityUtils.toString(commentResponse.getEntity(), StandardCharsets.UTF_8);
                        JSONArray comments = JSON.parseArray(commentBody);

                        for (int j = 0; j < comments.size(); j++) {
                            JSONObject comment = comments.getJSONObject(j);
                            JSONObject commentUser = comment.getJSONObject("user");
                            if (commentUser != null && targetUser.equals(commentUser.getString("login"))) {
                                result.put("reviewOthersPrCount", result.get("reviewOthersPrCount") + 1);
                                result.put("reviewApprovedCount", result.get("reviewApprovedCount") + 1);
                                System.out.println("✅ PR #" + prNumber + " 检测到目标用户评论，评审数+1");
                            }
                        }
                    }
                }
                page++;
            } catch (Exception e) {
                System.err.println("⚠️ PR列表请求异常：" + e.getMessage());
                page++;
                continue;
            }
        }

        System.out.println("\n评审统计结果：");
        System.out.println("参与他人PR评审数：" + result.get("reviewOthersPrCount"));
        System.out.println("评审意见被采纳数：" + result.get("reviewApprovedCount"));
        return result;
    }



    private Map<String, Integer> getIssueStats(String owner, String repo, String targetUser) throws IOException {
        Map<String, Integer> result = new HashMap<>();
        int validIssueCount = 0;
        int solvedIssueCount = 0;
        int page = 1;
        while (page <= MAX_PAGE) {
            String currentToken = tokenManager.getCurrentUsingToken(1);
            String issueUrl = String.format(
                    "%srepos/%s/%s/issues?state=all&page=%d&per_page=%d&access_token=%s",
                    GITEE_API_ROOT, owner, repo, page, PER_PAGE, currentToken == null ? "" : currentToken
            );
            HttpGet request = createAuthRequest(issueUrl);

            try (CloseableHttpResponse response = httpClient.execute(request)) {
                totalRequestCount.incrementAndGet();
                tokenManager.incrementApiCallCount(1);
                printRequestProgress();
                int statusCode = response.getStatusLine().getStatusCode();

                if (statusCode == 404) {
                    break;
                }
                if (statusCode == 401 || statusCode == 403) {
                    tokenManager.checkAndSwitchTokenAfterRepo(1);
                    page++;
                    continue;
                }
                if (statusCode != 200) {
                    page++;
                    continue;
                }

                String responseBody = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                JSONArray issues = JSON.parseArray(responseBody);
                if (issues.isEmpty()) {
                    break;
                }

                for (int i = 0; i < issues.size(); i++) {
                    JSONObject issue = issues.getJSONObject(i);
                    if (issue.containsKey("pull_request") && issue.getJSONObject("pull_request") != null) {
                        continue;
                    }

                    JSONObject creator = issue.getJSONObject("user");
                    if (creator == null) {
                        continue;
                    }

                    String creatorLogin = creator.getString("login");
                    String targetUserTrim = targetUser.trim();
                    String creatorLoginTrim = (creatorLogin == null) ? "" : creatorLogin.trim();

                    if (targetUserTrim.equals(creatorLoginTrim)) {
                        String state = issue.getString("state");
                        String issueState = (state == null) ? "unknown" : state.toLowerCase();

                        if ("closed".equals(issueState)) {
                            solvedIssueCount++;
                        }

                        validIssueCount++;

                        Integer issueNumber = issue.getInteger("number");
                        String issueTitle = issue.getString("title");
                        String showNumber = (issueNumber == null) ? "未知编号" : issueNumber.toString();
                        String showTitle = (issueTitle == null || issueTitle.trim().isEmpty()) ? "无标题" : issueTitle.trim();

                        System.out.println("  ✅ 发起议题：#" + showNumber + " - " + showTitle +
                                " (状态: " + issueState + ")");
                    }
                }
                page++;
            } catch (Exception e) {
                System.err.println("⚠️ 议题查询异常（第" + page + "页）：" + e.getMessage());
                page++;
                continue;
            }
        }

        System.out.println("用户发起的有效议题数：" + validIssueCount);
        System.out.println("用户发起的已解决议题数：" + solvedIssueCount);

        result.put("validIssueCount", validIssueCount);
        result.put("solvedIssueCount", solvedIssueCount);
        return result;
    }

    private Map<String, Integer> getUserRepoStarStats(String targetUser) throws IOException {
        Map<String, Integer> result = new HashMap<>();
        int starTotalCount = 0;
        int mediumStarRepoCount = 0;
        int highStarRepoCount = 0;
        int page = 1;
        while (page <= MAX_PAGE) {
            String currentToken = tokenManager.getCurrentUsingToken(1);
            String repoUrl = String.format(
                    "%susers/%s/repos?type=owner&page=%d&per_page=%d&access_token=%s",
                    GITEE_API_ROOT, targetUser, page, PER_PAGE, currentToken == null ? "" : currentToken
            );
            HttpGet request = createAuthRequest(repoUrl);

            try (CloseableHttpResponse response = httpClient.execute(request)) {
                totalRequestCount.incrementAndGet();
                tokenManager.incrementApiCallCount(1);
                printRequestProgress();
                int statusCode = response.getStatusLine().getStatusCode();

                if (statusCode == 401 || statusCode == 403) {
                    tokenManager.checkAndSwitchTokenAfterRepo(1);
                    continue;
                }
                if (statusCode != 200) {
                    System.out.println("❌ 个人仓库查询失败，状态码: " + statusCode);
                    break;
                }

                String responseBody = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                JSONArray repos = JSON.parseArray(responseBody);
                if (repos.isEmpty()) {
                    break;
                }

                for (int i = 0; i < repos.size(); i++) {
                    JSONObject repo = repos.getJSONObject(i);
                    if (!repo.getBoolean("private")) {
                        int starCount = repo.getInteger("stargazers_count") != null ? repo.getInteger("stargazers_count") : 0;
                        String repoName = repo.getString("full_name");
                        starTotalCount += starCount;
                        System.out.println("  📦 仓库 " + repoName + " 星标数：" + starCount);

                        if (starCount >= 50 && starCount < 100) {
                            mediumStarRepoCount++;
                        } else if (starCount >= 100) {
                            highStarRepoCount++;
                        }
                    }
                }
                page++;
            }
        }

        System.out.println("个人公开仓库星标总数：" + starTotalCount);
        System.out.println("星标数 >= 50 且 < 100 的仓库数：" + mediumStarRepoCount);
        System.out.println("星标数 >= 100 的仓库数：" + highStarRepoCount);

        result.put("totalStars", starTotalCount);
        result.put("mediumStarRepoCount", mediumStarRepoCount);
        result.put("highStarRepoCount", highStarRepoCount);
        return result;
    }

    private int getMostUsedLanguageTypeCount(String targetUser) throws IOException {
        Set<String> targetLanguages = new HashSet<>();
        targetLanguages.add("Java");
        targetLanguages.add("Python");
        targetLanguages.add("Go");

        Set<String> foundLanguages = new HashSet<>();
        int page = 1;
        while (page <= MAX_PAGE) {
            String currentToken = tokenManager.getCurrentUsingToken(1);
            String repoUrl = String.format(
                    "%susers/%s/repos?type=owner&page=%d&per_page=%d&access_token=%s",
                    GITEE_API_ROOT, targetUser, page, PER_PAGE, currentToken == null ? "" : currentToken
            );
            HttpGet request = createAuthRequest(repoUrl);

            try (CloseableHttpResponse response = httpClient.execute(request)) {
                totalRequestCount.incrementAndGet();
                tokenManager.incrementApiCallCount(1);
                printRequestProgress();
                int statusCode = response.getStatusLine().getStatusCode();

                if (statusCode == 401 || statusCode == 403) {
                    tokenManager.checkAndSwitchTokenAfterRepo(1);
                    continue;
                }
                if (statusCode != 200) {
                    System.out.println("❌ 仓库语言查询失败，状态码: " + statusCode);
                    break;
                }

                String responseBody = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                JSONArray repos = JSON.parseArray(responseBody);
                if (repos.isEmpty()) {
                    break;
                }

                for (int i = 0; i < repos.size(); i++) {
                    JSONObject repo = repos.getJSONObject(i);
                    String language = repo.getString("language");
                    if (language != null && !language.trim().isEmpty() && targetLanguages.contains(language.trim())) {
                        foundLanguages.add(language.trim());
                        System.out.println("  📝 发现目标语言仓库：" + repo.getString("full_name") + " - " + language.trim());
                    }
                }
                page++;
            }
        }

        int languageTypeCount = foundLanguages.size();

        if (languageTypeCount > 0) {
            System.out.println("  📝 包含的目标语言：" + String.join(", ", foundLanguages));
        } else {
            System.out.println("  📝 未发现目标语言（Java/Python/Go）的仓库");
        }

        System.out.println("包含的语言种类数（Java/Python/Go）：" + languageTypeCount);
        return languageTypeCount;
    }


    /**
     * 创建带认证信息的HTTP GET请求
     * 包含请求间隔控制、User-Agent设置，确保API请求符合规范
     *
     * @param url 请求的完整URL，已包含访问令牌等认证参数
     * @return 配置好的HttpGet请求对象
     */
    protected HttpGet createAuthRequest(String url) {
        // 请求间隔控制，避免触发API频率限制
        try {
            TimeUnit.MILLISECONDS.sleep(REQUEST_INTERVAL);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("请求间隔中断：" + e.getMessage());
        }

        HttpGet request = new HttpGet(url);
        // 设置User-Agent请求头，模拟浏览器访问，提高请求成功率
        request.addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/120.0.0.0 Safari/537.36");
        return request;
    }

    public void setTokenManager(TokenManager tokenManager) {
        this.tokenManager = tokenManager;
    }
}