-- Datos de ejemplo: una fábrica de demostración para probar la aplicación.
-- Spring Boot lo ejecuta al arrancar, después de que Hibernate cree las tablas.
-- INSERT IGNORE: si los datos ya existen (clave única repetida) no hace nada.
-- Contraseña de todos los usuarios de prueba: Demo1234 (guardada con BCrypt).

INSERT IGNORE INTO usuarios (nombre, apellidos, email, password, rol, activo) VALUES
('Ana', 'Admin', 'admin@smartmaintenance.es', '$2a$10$UuTFBXh88Faitbvv25phY.zzsbFRy7hUNR15plmt7EeJ3onPLMYSu', 'ADMINISTRADOR', 1),
('Elena', 'Encargada', 'encargado@smartmaintenance.es', '$2a$10$UuTFBXh88Faitbvv25phY.zzsbFRy7hUNR15plmt7EeJ3onPLMYSu', 'ENCARGADO', 1),
('Tomás', 'Técnico', 'tecnico@smartmaintenance.es', '$2a$10$UuTFBXh88Faitbvv25phY.zzsbFRy7hUNR15plmt7EeJ3onPLMYSu', 'TECNICO', 1),
('Óscar', 'Operario', 'operario@smartmaintenance.es', '$2a$10$UuTFBXh88Faitbvv25phY.zzsbFRy7hUNR15plmt7EeJ3onPLMYSu', 'OPERARIO', 1);

INSERT IGNORE INTO maquinas (codigo, nombre, fabricante, modelo, numero_serie, ubicacion, fecha_instalacion, estado, descripcion) VALUES
('MAQ-0001', 'Prensa hidráulica', 'Hidrogarne', 'PH-150', 'HG-150-2019-044', 'Nave 1 - Línea A', '2019-03-12', 'OPERATIVA', 'Prensa de 150 toneladas para estampación.'),
('MAQ-0002', 'Cinta transportadora', 'Transnorm', 'TN-600', 'TN600-88231', 'Nave 1 - Línea A', '2020-06-01', 'AVERIADA', 'Cinta de 12 m entre la prensa y el embalaje.'),
('MAQ-0003', 'Compresor de aire', 'Atlas Copco', 'GA 30', 'AC-GA30-7781', 'Sala de compresores', '2018-11-20', 'OPERATIVA', 'Compresor de tornillo, 30 kW.'),
('MAQ-0004', 'Torno CNC', 'Pinacho', 'Smart Turn 200', 'PIN-ST200-1203', 'Nave 2 - Mecanizado', '2021-02-15', 'EN_MANTENIMIENTO', 'Torno de control numérico.'),
('MAQ-0005', 'Carretilla elevadora', 'Linde', 'E20', 'LND-E20-55120', 'Almacén', '2017-09-05', 'FUERA_DE_SERVICIO', 'Dada de baja: pendiente de sustitución.');
