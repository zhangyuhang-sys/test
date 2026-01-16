package org.example.demo123456.pojo;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 通用用户贡献数据表实体类（双平台+双仓库类型兼容）
 * 对应表：user_contribution
 */
@NoArgsConstructor
@AllArgsConstructor
@TableName("user_contribution")
public class UserContribution {
    /**
     * 主键ID
     */
    private Long id;

    /**
     * 目标用户名（贡献者）
     */
    private String username;

    /**
     * 仓库所有者
     */
    private String repoOwner;

    /**
     * 仓库名称
     */
    private String repoName;

    /**
     * 平台类型：1=Gitee，2=GitHub
     */
    private Integer platformType;

    /**
     * 仓库类型：1=自建仓库，2=非自建仓库
     */
    private Integer repoType;

    /**
     * PR合并数
     */
    private Integer prMergedCount;

    /**
     * 代码提交次数
     */
    private Integer codeCommitCount;

    /**
     * 代码新增行数
     */
    private Long codeAddLines;

    /**
     * 代码删除行数
     */
    private Long codeDeleteLines;

    /**
     * 参与他人PR评审数
     */
    private Integer prReviewCount;

    /**
     * 评审意见被采纳数
     */
    private Integer reviewAdoptCount;

    /**
     * 有效发起议题数
     */
    private Integer validIssueCount;

    /**
     * 议题被解决数（closed状态）
     */
    private Integer solvedIssueCount;

    /**
     * 个人公开仓库星标总数
     */
    private Long repoStarTotalCount;

    /**
     * 星标数 >= 50 且 < 100 的仓库数
     */
    private Integer mediumStarRepoCount;

    /**
     * 星标数 >= 100 的仓库数
     */
    private Integer highStarRepoCount;

    /**
     * 最常用语言种类数（限定Java/Python/Go或通用统计）
     */
    private Integer mostUsedLanguageTypeCount;

    /**
     * 数据新增时间
     */
    private Date createTime;

    /**
     * （仅新增，与create_time一致）
     */
    private Date updateTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRepoOwner() {
        return repoOwner;
    }

    public void setRepoOwner(String repoOwner) {
        this.repoOwner = repoOwner;
    }

    public String getRepoName() {
        return repoName;
    }

    public void setRepoName(String repoName) {
        this.repoName = repoName;
    }

    public Integer getPlatformType() {
        return platformType;
    }

    public void setPlatformType(Integer platformType) {
        this.platformType = platformType;
    }

    public Integer getRepoType() {
        return repoType;
    }

    public void setRepoType(Integer repoType) {
        this.repoType = repoType;
    }

    public Integer getPrMergedCount() {
        return prMergedCount;
    }

    public void setPrMergedCount(Integer prMergedCount) {
        this.prMergedCount = prMergedCount;
    }

    public Integer getCodeCommitCount() {
        return codeCommitCount;
    }

    public void setCodeCommitCount(Integer codeCommitCount) {
        this.codeCommitCount = codeCommitCount;
    }

    public Long getCodeAddLines() {
        return codeAddLines;
    }

    public void setCodeAddLines(Long codeAddLines) {
        this.codeAddLines = codeAddLines;
    }

    public Long getCodeDeleteLines() {
        return codeDeleteLines;
    }

    public void setCodeDeleteLines(Long codeDeleteLines) {
        this.codeDeleteLines = codeDeleteLines;
    }

    public Integer getPrReviewCount() {
        return prReviewCount;
    }

    public void setPrReviewCount(Integer prReviewCount) {
        this.prReviewCount = prReviewCount;
    }

    public Integer getReviewAdoptCount() {
        return reviewAdoptCount;
    }

    public void setReviewAdoptCount(Integer reviewAdoptCount) {
        this.reviewAdoptCount = reviewAdoptCount;
    }

    public Integer getValidIssueCount() {
        return validIssueCount;
    }

    public void setValidIssueCount(Integer validIssueCount) {
        this.validIssueCount = validIssueCount;
    }

    public Integer getSolvedIssueCount() {
        return solvedIssueCount;
    }

    public void setSolvedIssueCount(Integer solvedIssueCount) {
        this.solvedIssueCount = solvedIssueCount;
    }

    public Long getRepoStarTotalCount() {
        return repoStarTotalCount;
    }

    public void setRepoStarTotalCount(Long repoStarTotalCount) {
        this.repoStarTotalCount = repoStarTotalCount;
    }

    public Integer getMediumStarRepoCount() {
        return mediumStarRepoCount;
    }

    public void setMediumStarRepoCount(Integer mediumStarRepoCount) {
        this.mediumStarRepoCount = mediumStarRepoCount;
    }

    public Integer getHighStarRepoCount() {
        return highStarRepoCount;
    }

    public void setHighStarRepoCount(Integer highStarRepoCount) {
        this.highStarRepoCount = highStarRepoCount;
    }

    public Integer getMostUsedLanguageTypeCount() {
        return mostUsedLanguageTypeCount;
    }

    public void setMostUsedLanguageTypeCount(Integer mostUsedLanguageTypeCount) {
        this.mostUsedLanguageTypeCount = mostUsedLanguageTypeCount;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }
}