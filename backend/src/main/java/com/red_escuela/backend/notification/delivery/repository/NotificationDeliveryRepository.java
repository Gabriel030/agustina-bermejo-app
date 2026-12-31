package com.red_escuela.backend.notification.delivery.repository;

import com.red_escuela.backend.notification.delivery.domain.DeliveryCategory;
import com.red_escuela.backend.notification.delivery.domain.DeliveryChannel;
import com.red_escuela.backend.notification.delivery.domain.DeliveryStatus;
import com.red_escuela.backend.notification.delivery.entity.NotificationDelivery;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationDeliveryRepository extends JpaRepository<NotificationDelivery, Long> {

    String SKIP_LOCKED_TIMEOUT = "-2";

    boolean existsByDedupKeyAndChannel(String dedupKey, DeliveryChannel channel);

    Optional<NotificationDelivery> findByDedupKeyAndChannel(String dedupKey, DeliveryChannel channel);

    List<NotificationDelivery> findByChannelAndProviderMessageId(DeliveryChannel channel, String providerMessageId);

    List<NotificationDelivery> findByChannelAndProviderMessageIdIn(DeliveryChannel channel, Collection<String> providerMessageIds);

    @Query("""
            select min(d.sentAt) from NotificationDelivery d
            where d.channel = :channel and d.status in :statuses and d.providerMessageId is not null and d.sentAt >= :since""")
    Optional<Instant> findOldestSentAtSince(@Param("channel") DeliveryChannel channel, @Param("statuses") Collection<DeliveryStatus> statuses,
                                            @Param("since") Instant since);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = SKIP_LOCKED_TIMEOUT))
    @Query("select d from NotificationDelivery d where d.id = :id")
    Optional<NotificationDelivery> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select d.id from NotificationDelivery d
            where d.channel = :channel and d.category = :category and d.status in :statuses and d.scheduledFor = :scheduledFor
              and (d.notBefore is null or d.notBefore <= :now) and d.id > :afterId
            order by d.id""")
    List<Long> findDispatchableIds(@Param("channel") DeliveryChannel channel, @Param("category") DeliveryCategory category,
                                   @Param("statuses") List<DeliveryStatus> statuses,
                                   @Param("scheduledFor") LocalDate scheduledFor, @Param("now") Instant now,
                                   @Param("afterId") Long afterId, Pageable pageable);

    @Query("""
            select min(d.scheduledFor) from NotificationDelivery d
            where d.channel = :channel and d.category = :category and d.status in :statuses and d.scheduledFor <= :scheduledUpTo
              and (d.notBefore is null or d.notBefore <= :now)""")
    Optional<LocalDate> findOldestDueScheduledFor(@Param("channel") DeliveryChannel channel, @Param("category") DeliveryCategory category,
                                                  @Param("statuses") List<DeliveryStatus> statuses,
                                                  @Param("scheduledUpTo") LocalDate scheduledUpTo, @Param("now") Instant now);

    @Query("""
            select d.id from NotificationDelivery d
            where d.channel = :channel and d.category = :category and d.status in :statuses and d.scheduledFor <= :scheduledUpTo
              and (d.notBefore is null or d.notBefore <= :now)
            order by d.id""")
    List<Long> findDispatchableIdsUpTo(@Param("channel") DeliveryChannel channel, @Param("category") DeliveryCategory category,
                                       @Param("statuses") List<DeliveryStatus> statuses,
                                       @Param("scheduledUpTo") LocalDate scheduledUpTo, @Param("now") Instant now, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = SKIP_LOCKED_TIMEOUT))
    @Query("""
            select d from NotificationDelivery d
            where d.channel = :channel and d.category = :category and d.status in :statuses and d.scheduledFor = :scheduledFor
              and (d.notBefore is null or d.notBefore <= :now)
            order by d.priority, d.id""")
    List<NotificationDelivery> lockDispatchableByPriority(@Param("channel") DeliveryChannel channel, @Param("category") DeliveryCategory category,
                                                          @Param("statuses") List<DeliveryStatus> statuses,
                                                          @Param("scheduledFor") LocalDate scheduledFor, @Param("now") Instant now);

    @Query(value = "select count(*) from (select pg_advisory_xact_lock(:lockKey)) lock_acquired", nativeQuery = true)
    long lockDailyEmailSendingTurnUntilTransactionEnds(@Param("lockKey") long lockKey);

    @Query("""
            select d from NotificationDelivery d
            where d.channel = :channel and d.category = :category and d.status in :statuses and d.sentAt >= :from and d.sentAt < :until""")
    List<NotificationDelivery> findSentBetween(@Param("channel") DeliveryChannel channel, @Param("category") DeliveryCategory category,
                                               @Param("statuses") List<DeliveryStatus> statuses, @Param("from") Instant from, @Param("until") Instant until);

    @Query("""
            select count(d) from NotificationDelivery d
            where d.channel = :channel and d.category = :category and d.status in :statuses and d.sentAt >= :from and d.sentAt < :until""")
    long countSentBetween(@Param("channel") DeliveryChannel channel, @Param("category") DeliveryCategory category,
                          @Param("statuses") List<DeliveryStatus> statuses, @Param("from") Instant from, @Param("until") Instant until);

    @Query("""
            select count(d) from NotificationDelivery d
            where d.channel = :channel and d.category = :category and d.relatedEntityType = :relatedEntityType
              and d.relatedEntityId = :relatedEntityId and d.status in :statuses and d.sentAt >= :from and d.sentAt < :until""")
    long countSentForRelatedEntityBetween(@Param("channel") DeliveryChannel channel, @Param("category") DeliveryCategory category,
                                          @Param("relatedEntityType") String relatedEntityType, @Param("relatedEntityId") Long relatedEntityId,
                                          @Param("statuses") List<DeliveryStatus> statuses, @Param("from") Instant from, @Param("until") Instant until);

    Page<NotificationDelivery> findByChannel(DeliveryChannel channel, Pageable pageable);
}
