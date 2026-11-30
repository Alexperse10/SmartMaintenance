package com.smartmaintenance.model;

import com.smartmaintenance.model.enums.Rol;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Entidad JPA: persona que usa la aplicación (tabla "usuarios"). */
@Entity
@Table(name = "usuarios")
@Getter
@Setter
@NoArgsConstructor
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String nombre;

    @Column(length = 100)
    private String apellidos;

    /** Se usa como nombre de usuario en el login (RN-16: único). */
    @Column(nullable = false, unique = true, length = 120)
    private String email;

    /** Contraseña cifrada con BCrypt, nunca en texto plano. */
    @Column(nullable = false, length = 72)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Rol rol;

    /** Borrado lógico: un usuario desactivado no puede iniciar sesión. */
    private boolean activo = true;

    public String getNombreCompleto() {
        return apellidos == null ? nombre : nombre + " " + apellidos;
    }
}
