package com.deskpilot.repository;

import com.deskpilot.domain.Ticket;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface TicketRepository extends JpaRepository<Ticket, Long>, JpaSpecificationExecutor<Ticket> {

    @Query("select t.status, count(t) from Ticket t group by t.status")
    List<Object[]> countByStatus();

    @Query("select t.category, count(t) from Ticket t where t.status <> com.deskpilot.domain.TicketStatus.CLOSED group by t.category")
    List<Object[]> countOpenByCategory();

    @Query("select t.priority, count(t) from Ticket t where t.status <> com.deskpilot.domain.TicketStatus.CLOSED group by t.priority")
    List<Object[]> countOpenByPriority();

    @Query("select count(t) from Ticket t where t.assignee is null and t.status = com.deskpilot.domain.TicketStatus.OPEN")
    long countUnassignedOpen();
}
