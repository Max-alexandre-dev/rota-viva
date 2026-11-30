package com.equipe404.rotaviva.core.inventory;

import com.equipe404.rotaviva.core.centers.entity.Center;
import com.equipe404.rotaviva.core.centers.repository.CenterRepository;
import com.equipe404.rotaviva.core.coordinators.entity.Coordinator;
import com.equipe404.rotaviva.core.coordinators.repository.CoordinatorRepository;
import com.equipe404.rotaviva.core.resources.entity.Resource;
import com.equipe404.rotaviva.core.resources.repository.ResourceRepository;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.UUID;

/** Cria e remove os dados de apoio aos testes de estoque, respeitando a ordem das FKs. */
public record InventoryTestData(JdbcTemplate jdbc, CenterRepository centers, ResourceRepository resources,
                                CoordinatorRepository coordinators) {

    public void clean() {
        jdbc.update("delete from transfer_events");
        jdbc.update("delete from transfers");
        jdbc.update("delete from needs");
        jdbc.update("delete from stock_movements");
        jdbc.update("delete from processed_operations");
        jdbc.update("delete from stock_balance");
        centers.deleteAll();
        resources.deleteAll();
        coordinators.deleteAll();
    }

    public UUID center(String name) {
        return centers.saveAndFlush(Center.builder().name(name).region("Região").build()).getId();
    }

    public Long coordinator(String email) {
        return coordinators.saveAndFlush(Coordinator.builder().name("Coordenador").email(email).build()).getId();
    }

    public UUID resource(String name) {
        return resources.saveAndFlush(Resource.builder().name(name).unit("un")
                .estimatedUnitWeightKg(BigDecimal.ONE).build()).getId();
    }

    public void setReserved(UUID centerId, UUID resourceId, int reserved) {
        jdbc.update("update stock_balance set reserved = ? where center_id = ? and resource_id = ?",
                reserved, centerId, resourceId);
    }

    public void setOnHand(UUID centerId, UUID resourceId, int onHand) {
        jdbc.update("insert into stock_balance (center_id, resource_id, on_hand, reserved, version) "
                + "values (?, ?, 0, 0, 0) on conflict do nothing", centerId, resourceId);
        jdbc.update("update stock_balance set on_hand = ? where center_id = ? and resource_id = ?",
                onHand, centerId, resourceId);
    }

    public void setTransferStatus(UUID transferId, String status) {
        jdbc.update("update transfers set status = ? where id = ?", status, transferId);
    }

    public int count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Integer.class);
    }
}
