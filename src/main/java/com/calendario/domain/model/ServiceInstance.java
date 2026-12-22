/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.calendario.domain.model;

import com.calendario.app.model.ServiceInstanceState;

/**
 *
 * @author ITPB-RH
 */
public record ServiceInstance(Long serviceInstanceId, String employeeName, ServiceInstanceState status) {
}
