package com.smartmaintenance.repositories;

import com.smartmaintenance.model.Usuario;
import com.smartmaintenance.model.enums.Rol;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** Capa de persistencia de los usuarios. */
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    /** La usa el login (UsuarioDetailsService). */
    Optional<Usuario> findByEmail(String email);

    /** Técnicos activos para el desplegable "asignar técnico" (RN-06). */
    List<Usuario> findByRolAndActivoTrueOrderByNombreAsc(Rol rol);
}
