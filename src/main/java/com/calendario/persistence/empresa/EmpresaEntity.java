package com.calendario.persistence.empresa;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "empresa", schema = "public")
public class EmpresaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "tenant", nullable = false, length = 10, unique = true, updatable = false)
    public String tenant;

    @Column(name = "nit", nullable = false, length = 100)
    public String nit;

    @Column(name = "razon_social", nullable = false, length = 100)
    public String razonSocial;

    @Column(name = "correo_electronico", nullable = false, length = 100)
    public String correoElectronico;

    @Column(name = "fecha_registro", nullable = false, updatable = false)
    public LocalDateTime fechaRegistro;
}
