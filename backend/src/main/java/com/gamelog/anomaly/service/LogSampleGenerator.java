package com.gamelog.anomaly.service;

import com.gamelog.anomaly.domain.GameServer;
import com.gamelog.anomaly.domain.LogEntry;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 生成演示/模拟用的游戏日志，尽量贴近真实游戏服务器输出。
 */
@Component
public class LogSampleGenerator {

    private static final String[] INFO_MESSAGES = {
            "玩家登录成功 account=player_%d channel=WeChat",
            "匹配对局创建成功 matchId=M%d mode=RANKED",
            "对局结算完成 matchId=M%d duration=1260s result=WIN",
            "心跳上报正常 latency=%dms",
            "道具购买成功 account=player_%d itemId=ITEM_%d",
            "玩家进入地图 mapId=MAP_%d scene=GAME_WORLD",
            "每日任务进度更新 account=player_%d taskId=T%d",
            "排行榜数据刷新 season=S12 size=%d"
    };

    private static final String[] WARN_MESSAGES = {
            "网络抖动检测 latency=%dms playerId=P%d",
            "数据库连接池使用率 %d%%，接近告警线",
            "请求处理超时 timeout=%dms path=/api/match/create",
            "玩家掉线重连 playerId=P%d retry=%d",
            "Redis 慢查询耗时 %dms command=HGETALL",
            "匹配队列积压 size=%d，等待时间上升"
    };

    private static final String[] ERROR_MESSAGES = {
            "java.sql.SQLException: Connection refused to mysql-01:3306",
            "java.lang.OutOfMemoryError: Java heap space",
            "Redis timeout: command GET exceeded 2000ms",
            "玩家状态同步失败 playerId=P%d cause=timeout",
            "java.util.concurrent.TimeoutException: Matchmaking timeout after 5000ms",
            "java.io.IOException: Broken pipe when writing response"
    };

    private static final String[] FATAL_MESSAGES = {
            "游戏进程异常退出 signal=11 pid=%d",
            "无法连接匹配服 match-service:9000，节点停止服务",
            "磁盘空间不足 remaining=128MB path=/data/game",
            "数据库主库不可用，切换失败，节点已下线"
    };

    /** 随机生成一条日志。 */
    public LogEntry randomLog(GameServer server, LocalDateTime time, Random random) {
        int roll = random.nextInt(100);
        String level;
        if (roll < 70) {
            level = "INFO";
        } else if (roll < 85) {
            level = "WARN";
        } else if (roll < 96) {
            level = "ERROR";
        } else {
            level = "FATAL";
        }
        return build(server, time, level, pick(level, random), random);
    }

    /** 生成一组"故障注入"日志：OOM、连接超时、进程退出。 */
    public List<LogEntry> incidentLogs(GameServer server, LocalDateTime now) {
        Random random = new Random();
        List<LogEntry> logs = new ArrayList<>();

        for (int i = 0; i < 18; i++) {
            logs.add(build(server, now.minusSeconds(random.nextInt(180)), "ERROR",
                    "java.lang.OutOfMemoryError: Java heap space", random));
        }
        for (int i = 0; i < 12; i++) {
            logs.add(build(server, now.minusSeconds(random.nextInt(180)), "ERROR",
                    "java.net.SocketTimeoutException: timeout", random));
        }
        for (int i = 0; i < 8; i++) {
            logs.add(build(server, now.minusSeconds(random.nextInt(180)), "WARN",
                    "请求处理超时 timeout=5000ms path=/api/match/create", random));
        }
        for (int i = 0; i < 2; i++) {
            logs.add(build(server, now.minusSeconds(random.nextInt(120)), "FATAL",
                    "游戏进程异常退出 signal=11 pid=" + (20000 + random.nextInt(9999)), random));
        }
        return logs;
    }

    private String pick(String level, Random random) {
        String[] pool = switch (level) {
            case "INFO" -> INFO_MESSAGES;
            case "WARN" -> WARN_MESSAGES;
            case "ERROR" -> ERROR_MESSAGES;
            default -> FATAL_MESSAGES;
        };
        String template = pool[random.nextInt(pool.length)];
        int placeholders = countPlaceholders(template);
        Object[] args = new Object[placeholders];
        for (int i = 0; i < placeholders; i++) {
            args[i] = switch (i % 3) {
                case 0 -> 100 + random.nextInt(900);
                case 1 -> 100000 + random.nextInt(900000);
                default -> 1000 + random.nextInt(9000);
            };
        }
        return args.length == 0 ? template : String.format(template, args);
    }

    private int countPlaceholders(String template) {
        int count = 0;
        for (int i = 0; i < template.length() - 1; i++) {
            if (template.charAt(i) == '%' && template.charAt(i + 1) == 'd') {
                count++;
            }
        }
        return count;
    }

    private LogEntry build(GameServer server, LocalDateTime time, String level,
                           String message, Random random) {
        LogEntry log = new LogEntry();
        log.setServerId(server.getId());
        log.setServerName(server.getName());
        log.setLogTime(time);
        log.setLevel(level);
        log.setLogger(loggerOf(level, random));
        log.setMessage(message);
        log.setTraceId(String.format("trace-%08x", random.nextInt()));
        log.setPlayerId("P" + (100000 + random.nextInt(900000)));
        return log;
    }

    private String loggerOf(String level, Random random) {
        String[] pool = switch (level) {
            case "INFO" -> new String[]{"GameServer", "MatchService", "PlayerService", "PaymentService"};
            case "WARN" -> new String[]{"NetworkMonitor", "DBPool", "RedisClient"};
            case "ERROR" -> new String[]{"GameServer", "DBPool", "RedisClient", "MatchService"};
            default -> new String[]{"GameServer", "Supervisor", "DBPool"};
        };
        return pool[random.nextInt(pool.length)];
    }
}
