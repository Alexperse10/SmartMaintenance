-- Automatizaciones en MySQL (temario de Bases de datos de 1º): 2 triggers y 1 evento.
-- Se ejecuta UNA vez, a mano, después del primer arranque (cuando Hibernate ya ha creado las tablas):
--   docker exec -i smartmaintenance-db mysql -usmart -psmart smartmaintenance < src/main/resources/db/triggers_eventos.sql
-- (El usuario necesita permisos de TRIGGER y EVENT; si falla, ejecutarlo como root.)

DELIMITER //

-- RN-14: al registrar un repuesto usado en una orden, descontar el stock.
DROP TRIGGER IF EXISTS trg_descontar_stock //
CREATE TRIGGER trg_descontar_stock
AFTER INSERT ON repuestos_usados
FOR EACH ROW
BEGIN
    UPDATE repuestos SET stock = stock - NEW.cantidad WHERE id = NEW.repuesto_id;
END //

-- RN-10: al finalizar una orden, la máquina vuelve a OPERATIVA
-- (salvo una revisión preventiva que no ha sido correcta o que le quede otra avería abierta).
DROP TRIGGER IF EXISTS trg_orden_finalizada //
CREATE TRIGGER trg_orden_finalizada
AFTER UPDATE ON ordenes_trabajo
FOR EACH ROW
BEGIN
    IF NEW.estado = 'FINALIZADA' AND OLD.estado <> 'FINALIZADA'
       AND (NEW.revision_correcta IS NULL OR NEW.revision_correcta = 1) THEN
        UPDATE maquinas SET estado = 'OPERATIVA'
        WHERE id = NEW.maquina_id
          AND NOT EXISTS (SELECT 1 FROM averias a
                          WHERE a.maquina_id = NEW.maquina_id
                            AND a.estado IN ('PENDIENTE', 'ASIGNADA', 'EN_REPARACION'));
    END IF;
END //

-- RN-12: cada día a las 06:00, crear las órdenes preventivas de los planes que vencen en 7 días o menos.
DROP EVENT IF EXISTS ev_generar_preventivas //
CREATE EVENT ev_generar_preventivas
ON SCHEDULE EVERY 1 DAY STARTS (CURRENT_DATE + INTERVAL 1 DAY + INTERVAL 6 HOUR)
DO
BEGIN
    INSERT INTO ordenes_trabajo (numero, maquina_id, tipo, plan_id, tecnico_id, descripcion,
                                 prioridad, estado, fecha_creacion, fecha_prevista)
    SELECT CONCAT('OT-', YEAR(NOW()), '-P', LPAD(p.id, 3, '0'), DATE_FORMAT(NOW(), '%j')),
           p.maquina_id, 'PREVENTIVO', p.id, p.responsable_id, p.tareas,
           'MEDIA', IF(p.responsable_id IS NULL, 'PENDIENTE', 'ASIGNADA'), NOW(), p.proxima_revision
    FROM planes_preventivos p
    JOIN maquinas m ON m.id = p.maquina_id
    WHERE p.activo = 1
      AND p.proxima_revision <= CURRENT_DATE + INTERVAL 7 DAY
      AND m.estado <> 'FUERA_DE_SERVICIO'
      AND NOT EXISTS (SELECT 1 FROM ordenes_trabajo o
                      WHERE o.plan_id = p.id AND o.estado NOT IN ('FINALIZADA', 'CANCELADA'));
END //

DELIMITER ;
