package com.rental.common;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 事务工具：在当前事务提交成功后再执行 Redis 侧操作，避免数据库回滚导致缓存不一致
 * 缓存一致性策略是“先写数据库、事务提交后再删缓存”：若在事务提交前删缓存，
 * 其他请求可能在提交前又把旧数据读回缓存；用 afterCommit 保证只有提交成功才失效缓存
 */
public final class TxUtils {

    private TxUtils() {
    }

    public static void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}
