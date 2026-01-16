package org.example.demo123456.pojo;

import com.baomidou.mybatisplus.annotation.TableName;

import org.example.demo123456.Service.PlatformUser;

import java.util.Date;



@TableName("gitee_user")
public class GiteeUser implements PlatformUser {
    /**
     * 主键ID
     */
    private Long id;

    /**
     * Gitee目标用户名（贡献者用户名）
     */
    private String targetUsername;

    /**
     * Gitee业务过期时间（用于定时任务筛选过期用户）
     */
    private Date businessExpireTime;

    /**
     * 数据入库时间
     */
    private Date createTime;

    /**
     * 数据最后更新时间
     */
    private Date updateTime;

    public GiteeUser(Long id, String targetUsername, Date businessExpireTime, Date createTime, Date updateTime) {
        this.id = id;
        this.targetUsername = targetUsername;
        this.businessExpireTime = businessExpireTime;
        this.createTime = createTime;
        this.updateTime = updateTime;
    }

    public GiteeUser() {
    }

    // ========== 手动实现 PlatformUser 接口的所有方法 ==========
    @Override
    public Long getId() {
        return this.id;
    }

    @Override
    public String getTargetUsername() {
        return this.targetUsername;
    }

    @Override
    public Date getBusinessExpireTime() {
        return this.businessExpireTime;
    }

    @Override
    public void setBusinessExpireTime(Date businessExpireTime) {
        this.businessExpireTime = businessExpireTime;
    }
}