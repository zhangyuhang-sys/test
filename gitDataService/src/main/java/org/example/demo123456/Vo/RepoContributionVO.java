package org.example.demo123456.Vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.example.demo123456.Dto.ContributionDTO;
import org.example.demo123456.Dto.RepoDTO;

import java.util.Date;

/**
 * 仓库+最新贡献数据 组合VO
 */

public class RepoContributionVO {
    // 仓库信息
    @JsonProperty("repoDTO") // 强制序列化该字段
    private RepoDTO repoDTO;
    // 最新贡献数据
    @JsonProperty("contributionDTO") // 强制序列化该字段
    private ContributionDTO contributionDTO;
    // 平台类型（1=Gitee，2=GitHub）
    @JsonProperty("platformType") // 强制序列化该字段
    private Integer platformType;

    @Override
    public String toString() {
        return "RepoContributionVO{" +
                "repoDTO=" + repoDTO +
                ", contributionDTO=" + contributionDTO +
                ", platformType=" + platformType +
                ", repoType=" + repoType +
                ", latestCreateTime=" + latestCreateTime +
                '}';
    }

    // 仓库类型（1=自建，2=非自建）
    @JsonProperty("repoType") // 强制序列化该字段
    private Integer repoType;
    // 最新数据创建时间（用于标识数据时效性）
    @JsonProperty("latestCreateTime") // 强制序列化该字段
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date latestCreateTime;
    public RepoContributionVO(RepoDTO repoDTO, ContributionDTO contributionDTO, Integer platformType, Integer repoType, Date latestCreateTime) {
        this.repoDTO = repoDTO;
        this.contributionDTO = contributionDTO;
        this.platformType = platformType;
        this.repoType = repoType;
        this.latestCreateTime = latestCreateTime;
    }

    public RepoContributionVO() {
    }

    public RepoDTO getRepoDTO() {
        return repoDTO;
    }

    public void setRepoDTO(RepoDTO repoDTO) {
        this.repoDTO = repoDTO;
    }

    public ContributionDTO getContributionDTO() {
        return contributionDTO;
    }

    public void setContributionDTO(ContributionDTO contributionDTO) {
        this.contributionDTO = contributionDTO;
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

    public Date getLatestCreateTime() {
        return latestCreateTime;
    }

    public void setLatestCreateTime(Date latestCreateTime) {
        this.latestCreateTime = latestCreateTime;
    }
}