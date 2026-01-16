package org.example.demo123456.Service;

import lombok.Data;

import java.util.Date;
public interface PlatformUser {
    Long getId();
    String getTargetUsername();
    Date getBusinessExpireTime();
    void setBusinessExpireTime(Date businessExpireTime);
}
