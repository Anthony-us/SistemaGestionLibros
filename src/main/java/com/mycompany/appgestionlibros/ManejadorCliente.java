package com.mycompany.appgestionlibros;

import Modelo.Libro;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.ArrayList;

public class ManejadorCliente extends Thread{
    private Socket socket;
    private int numeroCliente;
    private ObjectOutputStream salida;
    private ObjectInputStream entrada;
    private LibroDAO dao;

    private static int secuenciaNumero = 1;
    private static ArrayList<ManejadorCliente> clientes = new ArrayList<>();

    public ManejadorCliente(Socket socket) {
        this.socket = socket;
        this.numeroCliente = secuenciaNumero++;
    }

    @Override
    public void run() {
        try {
            salida = new ObjectOutputStream(socket.getOutputStream());
            entrada = new ObjectInputStream(socket.getInputStream());
            dao = new LibroDAO();
            clientes.add(this);
            System.out.println("Cliente #" + numeroCliente + " conectado.");
            enviar(numeroCliente);

            while (true) {
                String accion = (String) entrada.readObject();

                if (accion.equals("LISTAR")) {
                    listar();
                } else if (accion.equals("AGREGAR")) {
                    agregar();
                } else if (accion.equals("EDITAR")) {
                    editar();
                } else if (accion.equals("ELIMINAR")) {
                    eliminar();
                } else {
                    enviar("ERROR_ACCION");
                }
            }

        } catch (Exception ex) {
            System.out.println("Cliente #" + numeroCliente + " desconectado: "
                    + socket.getInetAddress());

            try {
                socket.close();
            } catch (IOException e) {
                System.out.println("Error cerrando el socket: " + e.getMessage());
            }

            clientes.remove(this);
        }
    }

    // ===== METODOS =======
    private void listar() {
        try {
            ArrayList<Libro> lista = dao.listarLibros();
            enviar(lista);
        } catch (Exception ex) {
            enviar("ERROR_SQL");
        }
    }

    private void agregar() {
        try {
            Libro nuevo = (Libro) entrada.readObject();
            if (nuevo == null) {
                enviar("ERROR_DATOS");
                return;
            }
            if (dao.insertarLibro(nuevo)) {
                enviar("OK_AGREGADO");
                broadcast();
            } else {
                enviar("ERROR_SQL");
            }
        } catch (Exception ex) {
            enviar("ERROR_SQL");
        }
    }

    private void editar() {
        try {
            Libro editar = (Libro) entrada.readObject();
            if (editar == null) {
                enviar("ERROR_DATOS");
                return;
            }
            if (dao.editarLibro(editar)) {
                enviar("OK_EDITADO");
                broadcast();
            } else {
                enviar("ERROR_SQL");
            }
        } catch (Exception ex) {
            enviar("ERROR_SQL");
        }
    }

    private void eliminar() {
        try {
            int codigo = (int) entrada.readObject();
            if (dao.eliminarProducto(codigo)) {
                enviar("OK_ELIMINADO");
                broadcast();
            } else {
                enviar("ERROR_SQL");
            }
        } catch (Exception ex) {
            enviar("ERROR_SQL");
        }
    }

    private void enviar(Object obj) {
        try {
            salida.writeObject(obj);
            salida.flush();
        } catch (IOException ex) {
            System.out.println("Error enviando datos al cliente #" + numeroCliente);
        }
    }

    private static void broadcast() {
        for (ManejadorCliente cliente : clientes) {
            cliente.enviar("ACTUALIZAR");
        }
    }
}
