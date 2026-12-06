package org.javaboy.tienchin.clue.domain.vo;

import org.javaboy.tienchin.common.core.domain.BaseEntity;

public class ClueVO extends BaseEntity {
    private String name;
    private String phone;
    private Integer channelId;

    private Integer status;

    private String owner;

    /**
     * 只看需要重新转派的线索
     */
    private Boolean transfer;

    public Boolean getTransfer() {
        return transfer;
    }

    public void setTransfer(Boolean transfer) {
        this.transfer = transfer;
    }

    public String getOwner() {
        return owner;
    }

    public void setOwner(String owner) {
        this.owner = owner;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Integer getChannelId() {
        return channelId;
    }

    public void setChannelId(Integer channelId) {
        this.channelId = channelId;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }
}
