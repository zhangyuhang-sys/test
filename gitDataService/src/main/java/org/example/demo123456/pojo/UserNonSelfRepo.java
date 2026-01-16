package org.example.demo123456.pojo;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 用户-非自建仓库关联表实体类
 * 对应表：user_non_self_repo
 */

@NoArgsConstructor
@AllArgsConstructor
@TableName("user_non_self_repo")
public class UserNonSelfRepo {
    /**
     * 主键ID
     */
    private Long id;

    /**
     * 关联用户名（对应gitee_user/target_username 或 github_user/target_username）
     */
    private String username;

    /**
     * 平台类型：1=Gitee，2=GitHub（区分关联的用户表）
     */
    private Integer platformType;



    /**
     * 仓库所有者（拆分字段：如renrenio，便于单独查询）
     */
    private String repoOwner;

    /**
     * 仓库名称（拆分字段：如renren-security，便于单独查询）
     */
    private String repoName;

    /**
     * 关联关系入库时间
     */
    private Date createTime;

    /**
     * 关联关系最后更新时间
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

    public Integer getPlatformType() {
        return platformType;
    }

    public void setPlatformType(Integer platformType) {
        this.platformType = platformType;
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
