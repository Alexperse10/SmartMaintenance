-- Datos de ejemplo: una fábrica de demostración para probar la aplicación.
-- Spring Boot lo ejecuta en CADA arranque, después de que Hibernate cree las tablas.
-- Por eso cada INSERT es "idempotente" (si los datos ya están, no hace nada):
--   * INSERT IGNORE en las tablas con una columna única (email, código, número de orden).
--   * INSERT ... SELECT ... WHERE NOT EXISTS en las que no tienen columna única.
-- Las claves ajenas no se escriben a mano (1, 2, 3...): se buscan por su código o email con JOIN.
-- Las fechas son relativas a hoy (CURRENT_DATE - INTERVAL n DAY) para que la demo tenga
-- revisiones próximas y vencidas el día que se cree la base de datos.
-- Contraseña de todos los usuarios de prueba: Demo1234 (guardada con BCrypt).

-- ---------------------------------------------------------------- Usuarios (uno por rol + uno más de técnico y operario)
INSERT IGNORE INTO usuarios (nombre, apellidos, email, password, rol, activo) VALUES
('Ana', 'Admin', 'admin@smartmaintenance.es', '$2a$10$UuTFBXh88Faitbvv25phY.zzsbFRy7hUNR15plmt7EeJ3onPLMYSu', 'ADMINISTRADOR', 1),
('Elena', 'Encargada', 'encargado@smartmaintenance.es', '$2a$10$UuTFBXh88Faitbvv25phY.zzsbFRy7hUNR15plmt7EeJ3onPLMYSu', 'ENCARGADO', 1),
('Tomás', 'Técnico', 'tecnico@smartmaintenance.es', '$2a$10$UuTFBXh88Faitbvv25phY.zzsbFRy7hUNR15plmt7EeJ3onPLMYSu', 'TECNICO', 1),
('Lucía', 'Técnica', 'tecnico2@smartmaintenance.es', '$2a$10$UuTFBXh88Faitbvv25phY.zzsbFRy7hUNR15plmt7EeJ3onPLMYSu', 'TECNICO', 1),
('Óscar', 'Operario', 'operario@smartmaintenance.es', '$2a$10$UuTFBXh88Faitbvv25phY.zzsbFRy7hUNR15plmt7EeJ3onPLMYSu', 'OPERARIO', 1),
('Marta', 'Operaria', 'operario2@smartmaintenance.es', '$2a$10$UuTFBXh88Faitbvv25phY.zzsbFRy7hUNR15plmt7EeJ3onPLMYSu', 'OPERARIO', 1);

-- ---------------------------------------------------------------- Máquinas
-- El estado encaja con el resto de datos: MAQ-0002 tiene una avería abierta (AVERIADA)
-- y MAQ-0004 una revisión preventiva en curso (EN_MANTENIMIENTO).
INSERT IGNORE INTO maquinas (codigo, nombre, fabricante, modelo, numero_serie, ubicacion, fecha_instalacion, estado, descripcion) VALUES
('MAQ-0001', 'Prensa hidráulica', 'Hidrogarne', 'PH-150', 'HG-150-2019-044', 'Nave 1 - Línea A', '2019-03-12', 'OPERATIVA', 'Prensa de 150 toneladas para estampación.'),
('MAQ-0002', 'Cinta transportadora', 'Transnorm', 'TN-600', 'TN600-88231', 'Nave 1 - Línea A', '2020-06-01', 'AVERIADA', 'Cinta de 12 m entre la prensa y el embalaje.'),
('MAQ-0003', 'Compresor de aire', 'Atlas Copco', 'GA 30', 'AC-GA30-7781', 'Sala de compresores', '2018-11-20', 'OPERATIVA', 'Compresor de tornillo, 30 kW.'),
('MAQ-0004', 'Torno CNC', 'Pinacho', 'Smart Turn 200', 'PIN-ST200-1203', 'Nave 2 - Mecanizado', '2021-02-15', 'EN_MANTENIMIENTO', 'Torno de control numérico.'),
('MAQ-0005', 'Carretilla elevadora', 'Linde', 'E20', 'LND-E20-55120', 'Almacén', '2017-09-05', 'FUERA_DE_SERVICIO', 'Dada de baja: pendiente de sustitución.'),
('MAQ-0006', 'Robot de soldadura', 'Fanuc', 'ARC Mate 100iD', 'FAN-AM100-3391', 'Nave 2 - Soldadura', '2022-04-18', 'OPERATIVA', 'Robot de 6 ejes para soldadura MIG.'),
('MAQ-0007', 'Inyectora de plástico', 'Engel', 'Victory 120', 'ENG-V120-0715', 'Nave 3 - Inyección', '2023-01-09', 'OPERATIVA', 'Inyectora de 120 toneladas para piezas de embalaje.');

-- ---------------------------------------------------------------- Repuestos
-- REP-0002 está en su stock mínimo para que el dashboard muestre el aviso de stock bajo (RN-14).
INSERT IGNORE INTO repuestos (codigo, descripcion, stock, stock_minimo, precio, proveedor) VALUES
('REP-0001', 'Filtro de aceite para compresor GA 30', 6, 2, 24.50, 'Atlas Copco Ibérica'),
('REP-0002', 'Banda de cinta transportadora 600 mm (12 m)', 1, 1, 189.00, 'Transnorm'),
('REP-0003', 'Rodamiento rígido de bolas 6204', 20, 5, 6.80, 'Rodamientos Levante'),
('REP-0004', 'Kit de juntas para cilindro hidráulico', 3, 2, 45.00, 'Hidrogarne'),
('REP-0005', 'Aceite hidráulico HLP 46 (20 L)', 4, 2, 89.90, 'Suministros Industriales Alicante'),
('REP-0006', 'Plaquitas de corte CNC (caja de 10)', 8, 3, 32.00, 'Pinacho');

-- ---------------------------------------------------------------- Planes preventivos
-- Prensa: vence en 3 días (el evento diario le creará su orden, RN-12).
-- Compresor: vencido hace 5 días (se verá en rojo, RN-13). Torno: tiene su orden en curso.
INSERT INTO planes_preventivos (maquina_id, responsable_id, tareas, periodicidad, ultima_revision, proxima_revision, activo)
SELECT m.id, u.id, p.tareas, p.periodicidad, p.ultima, p.proxima, 1
FROM (
    SELECT 'MAQ-0001' AS codigo, 'tecnico@smartmaintenance.es' AS email,
           'Revisar nivel y estado del aceite, comprobar presión de trabajo y fugas, engrasar guías.' AS tareas,
           'MENSUAL' AS periodicidad, CURRENT_DATE - INTERVAL 27 DAY AS ultima, CURRENT_DATE + INTERVAL 3 DAY AS proxima
    UNION ALL SELECT 'MAQ-0003', 'tecnico2@smartmaintenance.es',
           'Cambiar filtro de aceite, limpiar refrigerador y purgar condensados.',
           'TRIMESTRAL', CURRENT_DATE - INTERVAL 95 DAY, CURRENT_DATE - INTERVAL 5 DAY
    UNION ALL SELECT 'MAQ-0004', 'tecnico@smartmaintenance.es',
           'Comprobar holguras de los ejes, limpiar virutas, revisar taladrina y lubricación.',
           'MENSUAL', CURRENT_DATE - INTERVAL 32 DAY, CURRENT_DATE - INTERVAL 2 DAY
    UNION ALL SELECT 'MAQ-0006', 'tecnico2@smartmaintenance.es',
           'Revisar cableado y antorcha, calibrar el punto central de la herramienta (TCP), copia de seguridad del programa.',
           'SEMESTRAL', CURRENT_DATE - INTERVAL 60 DAY, CURRENT_DATE + INTERVAL 120 DAY
    UNION ALL SELECT 'MAQ-0007', NULL,
           'Revisar resistencias del cilindro, presión de cierre y circuito de refrigeración del molde.',
           'ANUAL', NULL, CURRENT_DATE + INTERVAL 45 DAY
) p
JOIN maquinas m ON m.codigo = p.codigo
LEFT JOIN usuarios u ON u.email = p.email
WHERE NOT EXISTS (SELECT 1 FROM planes_preventivos x WHERE x.maquina_id = m.id);

-- ---------------------------------------------------------------- Averías
-- Solo la de la cinta (MAQ-0002) está abierta: como mucho una avería abierta por máquina (RN-05).
INSERT INTO averias (maquina_id, comunicada_por_id, descripcion, fecha_incidencia, prioridad, estado)
SELECT m.id, u.id, a.descripcion, a.fecha, a.prioridad, a.estado
FROM (
    SELECT 'MAQ-0002' AS codigo, 'operario@smartmaintenance.es' AS email,
           'La cinta se para cada pocos minutos y hace un ruido metálico en el rodillo motriz.' AS descripcion,
           TIMESTAMP(CURRENT_DATE - INTERVAL 1 DAY, '08:15:00') AS fecha, 'ALTA' AS prioridad, 'ASIGNADA' AS estado
    UNION ALL SELECT 'MAQ-0001', 'operario@smartmaintenance.es',
           'Fuga de aceite en el cilindro principal de la prensa.',
           TIMESTAMP(CURRENT_DATE - INTERVAL 40 DAY, '10:30:00'), 'ALTA', 'CERRADA'
    UNION ALL SELECT 'MAQ-0003', 'operario2@smartmaintenance.es',
           'Salta la protección térmica del compresor a la media hora de arrancar.',
           TIMESTAMP(CURRENT_DATE - INTERVAL 20 DAY, '07:50:00'), 'MEDIA', 'RESUELTA'
    UNION ALL SELECT 'MAQ-0006', 'operario2@smartmaintenance.es',
           'El robot se detiene con un error de comunicación con el controlador.',
           TIMESTAMP(CURRENT_DATE - INTERVAL 12 DAY, '16:05:00'), 'CRITICA', 'CERRADA'
) a
JOIN maquinas m ON m.codigo = a.codigo
JOIN usuarios u ON u.email = a.email
WHERE NOT EXISTS (SELECT 1 FROM averias x WHERE x.maquina_id = m.id AND x.descripcion = a.descripcion);

-- ---------------------------------------------------------------- Órdenes de trabajo
-- 4 finalizadas (historial y datos para el MTTR), 1 en curso y 1 asignada.
-- Las correctivas enlazan con su avería; las preventivas, con su plan.
INSERT IGNORE INTO ordenes_trabajo (numero, maquina_id, tipo, averia_id, plan_id, tecnico_id, descripcion, prioridad, estado,
                                    fecha_creacion, fecha_prevista, fecha_finalizacion, minutos_empleados, observaciones, revision_correcta)
SELECT o.numero, m.id, o.tipo, a.id, p.id, u.id, o.descripcion, o.prioridad, o.estado,
       o.creacion, o.prevista, o.fin, o.minutos, o.observaciones, o.correcta
FROM (
    SELECT 'OT-2026-0001' AS numero, 'MAQ-0001' AS codigo, 'CORRECTIVO' AS tipo, 'Fuga de aceite en el cilindro principal de la prensa.' AS averia,
           'tecnico@smartmaintenance.es' AS email, 'Localizar la fuga y sustituir las juntas del cilindro principal.' AS descripcion,
           'ALTA' AS prioridad, 'FINALIZADA' AS estado,
           TIMESTAMP(CURRENT_DATE - INTERVAL 40 DAY, '11:00:00') AS creacion, CURRENT_DATE - INTERVAL 39 DAY AS prevista,
           TIMESTAMP(CURRENT_DATE - INTERVAL 39 DAY, '13:00:00') AS fin, 180 AS minutos,
           'Cambiado el kit de juntas y repuesto el aceite. Probada a plena carga sin fugas.' AS observaciones, NULL AS correcta
    UNION ALL SELECT 'OT-2026-0002', 'MAQ-0003', 'CORRECTIVO', 'Salta la protección térmica del compresor a la media hora de arrancar.',
           'tecnico@smartmaintenance.es', 'Revisar la refrigeración del motor del compresor.', 'MEDIA', 'FINALIZADA',
           TIMESTAMP(CURRENT_DATE - INTERVAL 20 DAY, '08:30:00'), CURRENT_DATE - INTERVAL 19 DAY,
           TIMESTAMP(CURRENT_DATE - INTERVAL 19 DAY, '10:00:00'), 60,
           'Ventilador del motor obstruido: limpiado y cambiado el filtro de aceite.', NULL
    UNION ALL SELECT 'OT-2026-0003', 'MAQ-0006', 'CORRECTIVO', 'El robot se detiene con un error de comunicación con el controlador.',
           'tecnico2@smartmaintenance.es', 'Diagnosticar el error de comunicación robot-controlador.', 'CRITICA', 'FINALIZADA',
           TIMESTAMP(CURRENT_DATE - INTERVAL 12 DAY, '16:30:00'), CURRENT_DATE - INTERVAL 11 DAY,
           TIMESTAMP(CURRENT_DATE - INTERVAL 11 DAY, '09:35:00'), 95,
           'Cable del bus de comunicaciones dañado: sustituido y reiniciado el controlador.', NULL
    UNION ALL SELECT 'OT-2026-0004', 'MAQ-0001', 'PREVENTIVO', NULL,
           'tecnico@smartmaintenance.es', 'Revisar nivel y estado del aceite, comprobar presión de trabajo y fugas, engrasar guías.', 'MEDIA', 'FINALIZADA',
           TIMESTAMP(CURRENT_DATE - INTERVAL 30 DAY, '06:00:00'), CURRENT_DATE - INTERVAL 27 DAY,
           TIMESTAMP(CURRENT_DATE - INTERVAL 27 DAY, '12:00:00'), 120,
           'Revisión mensual correcta: niveles y presiones dentro de los márgenes.', 1
    UNION ALL SELECT 'OT-2026-0005', 'MAQ-0004', 'PREVENTIVO', NULL,
           'tecnico@smartmaintenance.es', 'Comprobar holguras de los ejes, limpiar virutas, revisar taladrina y lubricación.', 'MEDIA', 'EN_CURSO',
           TIMESTAMP(CURRENT_DATE - INTERVAL 4 DAY, '06:00:00'), CURRENT_DATE - INTERVAL 2 DAY, NULL, NULL, NULL, NULL
    UNION ALL SELECT 'OT-2026-0006', 'MAQ-0002', 'CORRECTIVO', 'La cinta se para cada pocos minutos y hace un ruido metálico en el rodillo motriz.',
           'tecnico2@smartmaintenance.es', 'Revisar el rodillo motriz y la tensión de la banda.', 'ALTA', 'ASIGNADA',
           TIMESTAMP(CURRENT_DATE - INTERVAL 1 DAY, '09:00:00'), CURRENT_DATE, NULL, NULL, NULL, NULL
) o
JOIN maquinas m ON m.codigo = o.codigo
JOIN usuarios u ON u.email = o.email
LEFT JOIN averias a ON a.maquina_id = m.id AND a.descripcion = o.averia
LEFT JOIN planes_preventivos p ON p.maquina_id = m.id AND o.tipo = 'PREVENTIVO';

-- ---------------------------------------------------------------- Historial de estados de las órdenes (RN-08)
-- El encargado crea y asigna; el técnico empieza y finaliza. Solo se insertan si la orden aún no tiene historial.
INSERT INTO cambios_estado_orden (orden_id, usuario_id, estado_anterior, estado_nuevo, fecha)
SELECT o.id, u.id, c.anterior, c.nuevo, c.fecha
FROM (
    SELECT 'OT-2026-0001' AS numero, 'encargado@smartmaintenance.es' AS email, NULL AS anterior, 'PENDIENTE' AS nuevo, TIMESTAMP(CURRENT_DATE - INTERVAL 40 DAY, '11:00:00') AS fecha
    UNION ALL SELECT 'OT-2026-0001', 'encargado@smartmaintenance.es', 'PENDIENTE', 'ASIGNADA', TIMESTAMP(CURRENT_DATE - INTERVAL 40 DAY, '11:05:00')
    UNION ALL SELECT 'OT-2026-0001', 'tecnico@smartmaintenance.es', 'ASIGNADA', 'EN_CURSO', TIMESTAMP(CURRENT_DATE - INTERVAL 39 DAY, '10:00:00')
    UNION ALL SELECT 'OT-2026-0001', 'tecnico@smartmaintenance.es', 'EN_CURSO', 'FINALIZADA', TIMESTAMP(CURRENT_DATE - INTERVAL 39 DAY, '13:00:00')
    UNION ALL SELECT 'OT-2026-0002', 'encargado@smartmaintenance.es', NULL, 'PENDIENTE', TIMESTAMP(CURRENT_DATE - INTERVAL 20 DAY, '08:30:00')
    UNION ALL SELECT 'OT-2026-0002', 'encargado@smartmaintenance.es', 'PENDIENTE', 'ASIGNADA', TIMESTAMP(CURRENT_DATE - INTERVAL 20 DAY, '08:35:00')
    UNION ALL SELECT 'OT-2026-0002', 'tecnico@smartmaintenance.es', 'ASIGNADA', 'EN_CURSO', TIMESTAMP(CURRENT_DATE - INTERVAL 19 DAY, '09:00:00')
    UNION ALL SELECT 'OT-2026-0002', 'tecnico@smartmaintenance.es', 'EN_CURSO', 'FINALIZADA', TIMESTAMP(CURRENT_DATE - INTERVAL 19 DAY, '10:00:00')
    UNION ALL SELECT 'OT-2026-0003', 'encargado@smartmaintenance.es', NULL, 'PENDIENTE', TIMESTAMP(CURRENT_DATE - INTERVAL 12 DAY, '16:30:00')
    UNION ALL SELECT 'OT-2026-0003', 'encargado@smartmaintenance.es', 'PENDIENTE', 'ASIGNADA', TIMESTAMP(CURRENT_DATE - INTERVAL 12 DAY, '16:32:00')
    UNION ALL SELECT 'OT-2026-0003', 'tecnico2@smartmaintenance.es', 'ASIGNADA', 'EN_CURSO', TIMESTAMP(CURRENT_DATE - INTERVAL 11 DAY, '08:00:00')
    UNION ALL SELECT 'OT-2026-0003', 'tecnico2@smartmaintenance.es', 'EN_CURSO', 'FINALIZADA', TIMESTAMP(CURRENT_DATE - INTERVAL 11 DAY, '09:35:00')
    UNION ALL SELECT 'OT-2026-0004', 'tecnico@smartmaintenance.es', NULL, 'ASIGNADA', TIMESTAMP(CURRENT_DATE - INTERVAL 30 DAY, '06:00:00')
    UNION ALL SELECT 'OT-2026-0004', 'tecnico@smartmaintenance.es', 'ASIGNADA', 'EN_CURSO', TIMESTAMP(CURRENT_DATE - INTERVAL 27 DAY, '10:00:00')
    UNION ALL SELECT 'OT-2026-0004', 'tecnico@smartmaintenance.es', 'EN_CURSO', 'FINALIZADA', TIMESTAMP(CURRENT_DATE - INTERVAL 27 DAY, '12:00:00')
    UNION ALL SELECT 'OT-2026-0005', 'tecnico@smartmaintenance.es', NULL, 'ASIGNADA', TIMESTAMP(CURRENT_DATE - INTERVAL 4 DAY, '06:00:00')
    UNION ALL SELECT 'OT-2026-0005', 'tecnico@smartmaintenance.es', 'ASIGNADA', 'EN_CURSO', TIMESTAMP(CURRENT_DATE - INTERVAL 2 DAY, '08:00:00')
    UNION ALL SELECT 'OT-2026-0006', 'encargado@smartmaintenance.es', NULL, 'PENDIENTE', TIMESTAMP(CURRENT_DATE - INTERVAL 1 DAY, '09:00:00')
    UNION ALL SELECT 'OT-2026-0006', 'encargado@smartmaintenance.es', 'PENDIENTE', 'ASIGNADA', TIMESTAMP(CURRENT_DATE - INTERVAL 1 DAY, '09:10:00')
) c
JOIN ordenes_trabajo o ON o.numero = c.numero
JOIN usuarios u ON u.email = c.email
WHERE NOT EXISTS (SELECT 1 FROM cambios_estado_orden x WHERE x.orden_id = o.id);

-- ---------------------------------------------------------------- Repuestos usados
-- Si el trigger trg_descontar_stock ya está instalado, al insertar estas filas descuenta el stock.
-- Por eso el id del repuesto se guarda antes en una variable (@rep): MySQL no deja que un trigger
-- modifique una tabla (repuestos) que la propia sentencia que lo dispara está leyendo (error 1442).
SET @rep = (SELECT id FROM repuestos WHERE codigo = 'REP-0004');
INSERT INTO repuestos_usados (orden_id, repuesto_id, cantidad)
SELECT o.id, @rep, 1 FROM ordenes_trabajo o
WHERE o.numero = 'OT-2026-0001' AND NOT EXISTS (SELECT 1 FROM repuestos_usados x WHERE x.orden_id = o.id AND x.repuesto_id = @rep);

SET @rep = (SELECT id FROM repuestos WHERE codigo = 'REP-0005');
INSERT INTO repuestos_usados (orden_id, repuesto_id, cantidad)
SELECT o.id, @rep, 1 FROM ordenes_trabajo o
WHERE o.numero = 'OT-2026-0001' AND NOT EXISTS (SELECT 1 FROM repuestos_usados x WHERE x.orden_id = o.id AND x.repuesto_id = @rep);

SET @rep = (SELECT id FROM repuestos WHERE codigo = 'REP-0001');
INSERT INTO repuestos_usados (orden_id, repuesto_id, cantidad)
SELECT o.id, @rep, 1 FROM ordenes_trabajo o
WHERE o.numero = 'OT-2026-0002' AND NOT EXISTS (SELECT 1 FROM repuestos_usados x WHERE x.orden_id = o.id AND x.repuesto_id = @rep);
