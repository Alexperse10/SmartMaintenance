-- Automatizaciones en MySQL (temario de Bases de datos de 1º): 2 triggers, 1 procedimiento y 1 evento.
-- Se ejecuta a mano después del primer arranque (cuando Hibernate ya ha creado las tablas).
-- Se puede repetir sin problemas: cada objeto se borra (DROP ... IF EXISTS) antes de crearlo.
--   docker exec -i smartmaintenance-db mysql -usmart -psmart smartmaintenance < src/main/resources/db/triggers_eventos.sql
-- (El usuario necesita permisos de TRIGGER, EVENT y CREATE ROUTINE; si falla, ejecutarlo como root.)

-- RN-08: un cambio de estado sin usuario lo ha hecho el sistema (el evento diario).
-- Hibernate (ddl-auto=update) no quita un NOT NULL de una tabla que ya existe, por eso se hace aquí.
ALTER TABLE cambios_estado_orden MODIFY usuario_id BIGINT NULL;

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

-- RN-12 (CU-13): crear las órdenes preventivas de los planes activos que vencen en 7 días o menos.
-- Está en un procedimiento para poder probarlo en cualquier momento con:  CALL sp_generar_preventivas();
DROP PROCEDURE IF EXISTS sp_generar_preventivas //
CREATE PROCEDURE sp_generar_preventivas()
BEGIN
    -- Misma fecha y hora para todas las órdenes de esta ejecución: así se localizan después.
    DECLARE ahora DATETIME DEFAULT NOW();
    DECLARE ultimo INT;

    -- 1. Último número del año (OT-AAAA-NNNN, el mismo formato que usa la aplicación).
    --    SUBSTRING(numero, 9) quita el prefijo "OT-2026-" (8 caracteres) y deja "NNNN".
    SELECT COALESCE(MAX(CAST(SUBSTRING(numero, 9) AS UNSIGNED)), 0) INTO ultimo
    FROM ordenes_trabajo
    WHERE numero LIKE CONCAT('OT-', YEAR(ahora), '-____');

    -- 2. Una orden por plan. ROW_NUMBER() numera las filas (1, 2, 3...) para continuar la numeración.
    --    Con responsable, la orden nace ASIGNADA; sin él, PENDIENTE.
    INSERT INTO ordenes_trabajo (numero, maquina_id, tipo, plan_id, tecnico_id, descripcion,
                                 prioridad, estado, fecha_creacion, fecha_prevista)
    SELECT CONCAT('OT-', YEAR(ahora), '-', LPAD(ultimo + ROW_NUMBER() OVER (ORDER BY p.proxima_revision, p.id), 4, '0')),
           p.maquina_id, 'PREVENTIVO', p.id, p.responsable_id, p.tareas,
           'MEDIA', IF(p.responsable_id IS NULL, 'PENDIENTE', 'ASIGNADA'), ahora, p.proxima_revision
    FROM planes_preventivos p
    JOIN maquinas m ON m.id = p.maquina_id
    WHERE p.activo = 1
      AND p.proxima_revision <= CURRENT_DATE + INTERVAL 7 DAY
      AND m.estado <> 'FUERA_DE_SERVICIO'                          -- flujo alternativo 4a
      AND NOT EXISTS (SELECT 1 FROM ordenes_trabajo o              -- no duplicar órdenes abiertas
                      WHERE o.plan_id = p.id AND o.estado NOT IN ('FINALIZADA', 'CANCELADA'));

    -- 3. RN-08: primer cambio de estado de cada orden nueva, hecho por el sistema (usuario NULL).
    INSERT INTO cambios_estado_orden (orden_id, usuario_id, estado_anterior, estado_nuevo, fecha)
    SELECT o.id, NULL, NULL, o.estado, ahora
    FROM ordenes_trabajo o
    WHERE o.tipo = 'PREVENTIVO' AND o.fecha_creacion = ahora
      AND NOT EXISTS (SELECT 1 FROM cambios_estado_orden c WHERE c.orden_id = o.id);
END //

-- El evento solo llama al procedimiento cada día a las 06:00.
-- (Hace falta el planificador activado: SET GLOBAL event_scheduler = ON; en MySQL 8 ya viene activado.)
DROP EVENT IF EXISTS ev_generar_preventivas //
CREATE EVENT ev_generar_preventivas
ON SCHEDULE EVERY 1 DAY STARTS (CURRENT_DATE + INTERVAL 1 DAY + INTERVAL 6 HOUR)
DO
    CALL sp_generar_preventivas() //

DELIMITER ;
