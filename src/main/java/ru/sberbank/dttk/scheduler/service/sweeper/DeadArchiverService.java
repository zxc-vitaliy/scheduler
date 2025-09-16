package ru.sberbank.dttk.scheduler.service.sweeper;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeadArchiverService {

    private final JdbcTemplate jdbc;
    private final int retentionDays;

    public DeadArchiverService(JdbcTemplate jdbc,
                               @Value("${scheduler.sweeper.dead-retention-days:7}") int retentionDays) {
        this.jdbc = jdbc;
        this.retentionDays = retentionDays;
    }

    @Transactional
    public int archiveOldDead() {
        // Переносим DEAD старше retention в архив и удаляем из основной таблицы.
        // Делается одной транзакцией, чтобы не потерять данные между шагами.

        // 1) Вставить в архив
        int inserted = jdbc.update("""
                INSERT INTO task_dead_archive (id, level, priority, partition_key, attempts, max_attempts,
                                               visible_after_ts, created_ts, updated_ts, payload_json)
                SELECT id, level, priority, partition_key, attempts, max_attempts,
                       visible_after_ts, created_ts, updated_ts, payload_json
                  FROM task
                 WHERE status='DEAD'
                   AND updated_ts < now() - make_interval(days => ?)
                """, retentionDays);

        if (inserted == 0) return 0;

        // 2) Удалить из основной
        int deleted = jdbc.update("""
                DELETE FROM task
                 WHERE status='DEAD'
                   AND updated_ts < now() - make_interval(days => ?)
                """, retentionDays);

        // ожидаем inserted == deleted, но возвращаем deleted как «сколько переместили»
        return deleted;
    }
}
