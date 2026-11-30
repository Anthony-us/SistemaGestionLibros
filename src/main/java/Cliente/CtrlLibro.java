package Cliente;

import Modelo.Genero;
import Modelo.Libro;
import java.awt.Color;
import java.awt.EventQueue;
import java.awt.Font;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.ArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JOptionPane;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

public class CtrlLibro {
    private Socket socket;
    private GestionLibros panel;
    private ObjectOutputStream salida;
    private ObjectInputStream entrada;
    private DefaultTableModel modeloTabla;
    private ArrayList<Libro> listaLibros = new ArrayList<>();

    private static final Logger logger = Logger.getLogger(CtrlLibro.class.getName());

    public void iniciar() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | UnsupportedLookAndFeelException ex) {
            logger.log(Level.SEVERE, null, ex);
        }
        
        EventQueue.invokeLater(() -> {
                panel = new GestionLibros();
                configurarVista();
                registrarEventos();
                conectarServidor();
                panel.setVisible(true);
        });
    }

    private void configurarVista() {
        panel.setLocationRelativeTo(null);

        modeloTabla = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        panel.tabProductos.setRowHeight(25);
        panel.tabProductos.getTableHeader().setReorderingAllowed(false);
        panel.tabProductos.getTableHeader().setFont(new Font("Verdana", Font.PLAIN, 18));
        panel.tabProductos.getTableHeader().setForeground(new Color(255, 153, 102));
        DefaultTableCellRenderer renderer = (DefaultTableCellRenderer) 
                panel.tabProductos.getTableHeader().getDefaultRenderer();
        renderer.setHorizontalAlignment(SwingConstants.CENTER);

        modeloTabla.addColumn("Codigo");
        modeloTabla.addColumn("Titulo");
        modeloTabla.addColumn("Precio");
        modeloTabla.addColumn("Genero");
        panel.tabProductos.setModel(modeloTabla);

        panel.tabProductos.getColumnModel().getColumn(0).setPreferredWidth(100);
        panel.tabProductos.getColumnModel().getColumn(1).setPreferredWidth(300);
        panel.tabProductos.getColumnModel().getColumn(2).setPreferredWidth(100);
        panel.tabProductos.getColumnModel().getColumn(3).setPreferredWidth(100);

        panel.txtCodigo.setEditable(false);
    }

    private void registrarEventos() {
        panel.btnAgregar.addActionListener(e -> agregar());
        panel.btnEditar.addActionListener(e -> editar());
        panel.btnEliminar.addActionListener(e -> eliminar());
        panel.btnLimpiar.addActionListener(e -> limpiarFormulario());
        panel.tabProductos.getSelectionModel()
                .addListSelectionListener(e -> seleccionarProducto());
    }

    private void conectarServidor() {
        try {
            socket = new Socket("localhost", 5000);
            salida = new ObjectOutputStream(socket.getOutputStream());
            entrada = new ObjectInputStream(socket.getInputStream());

            new Thread(() -> {
                try {
                    while (true) {
                        Object dato = entrada.readObject();

                        if (dato instanceof String) {
                            manejarRespuesta((String) dato);
                        } else if (dato instanceof ArrayList) {
                            actualizarTabla((ArrayList<Libro>) dato);
                        } else if (dato instanceof Integer) {
                            panel.setTitle("CLIENTE #" + dato);
                        }
                    }
                } catch (Exception e) {
                    System.out.println("Conexion cerrada.");
                }
            }).start();
            solicitarLista();

        } catch (IOException ex) {
            System.out.println("Exception Conectar Servidor: " + ex.getMessage());
        }
    }

    private void manejarRespuesta(String respuesta) {
        switch (respuesta) {
            case "ERROR_ACCION":
                JOptionPane.showMessageDialog(panel, "Accion invalida.");
                break;
            case "ERROR_SQL":
                JOptionPane.showMessageDialog(panel, "Error de base de datos.");
                break;
            case "ERROR_DATOS":
                JOptionPane.showMessageDialog(panel, "Datos invalidos.");
                break;
            case "OK_AGREGADO":
                JOptionPane.showMessageDialog(panel, "Producto agregado con exito.");
                limpiarFormulario();
                break;
            case "OK_EDITADO":
                JOptionPane.showMessageDialog(panel, "Producto editado con exito.");
                limpiarFormulario();
                break;
            case "OK_ELIMINADO":
                JOptionPane.showMessageDialog(panel, "Producto eliminado con exito.");
                limpiarFormulario();
                break;
            case "ACTUALIZAR":
                solicitarLista();
                break;
        }
    }

    private void actualizarTabla(ArrayList<Libro> libros) {
        listaLibros = libros;

        modeloTabla.setRowCount(0);

        for (Libro l : libros) {
            modeloTabla.addRow(new Object[]{
                l.getCodigo(),
                l.getTitulo(),
                "$" + l.getPrecio(),
                l.getGenero()
            });
        }
    }

    private void solicitarLista() {
        try {
            salida.writeObject("LISTAR");
            salida.flush();
        } catch (IOException ex) {
            System.out.println("Error solicitando lista de productos: " + ex.getMessage());
        }
    }

    private void limpiarFormulario() {
        panel.txtCodigo.setText("");
        panel.txtTitulo.setText("");
        panel.txtAutor.setText("");
        panel.txtPrecio.setText("");
        panel.txtDescripcion.setText("");
        panel.cboxGenero.setSelectedIndex(0);
        panel.tabProductos.clearSelection();

        panel.btnAgregar.setEnabled(true);
        panel.btnEliminar.setEnabled(false);
        panel.btnEditar.setEnabled(false);
    }

    private void agregar() {
        try {
            String titulo = panel.txtTitulo.getText();
            String autor = panel.txtAutor.getText();
            double precio = Double.parseDouble(panel.txtPrecio.getText());
            Genero genero = Genero.valueOf(
                    panel.cboxGenero.getSelectedItem().toString());
            String descripcion = panel.txtDescripcion.getText();

            if (titulo.length() < 1) {
                JOptionPane.showMessageDialog(panel, "Debe ingresar un titulo.");
                return;
            }
            if (autor.length() < 1) {
                JOptionPane.showMessageDialog(panel, "Debe ingresar un autor.");
                return;
            }

            if (precio <= 0) {
                JOptionPane.showMessageDialog(panel, "Debe ingresar un precio positivo.");
                return;
            }

            if (descripcion.length() < 1) {
                JOptionPane.showMessageDialog(panel, "Debe ingresar una descripcion.");
                return;
            }
            Libro l = new Libro(titulo, autor, precio, genero, descripcion);

            salida.writeObject("AGREGAR");
            salida.writeObject(l);
            salida.flush();

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(panel, "El precio debe ser un valor numerico.");
        } catch (IOException ex) {
            System.out.println("Exception Agregar: " + ex.getMessage());
        }
    }

    private void editar() {
        try {
            int codigo = Integer.parseInt(panel.txtCodigo.getText());
            String titulo = panel.txtTitulo.getText();
            String autor = panel.txtAutor.getText();
            double precio = Double.parseDouble(panel.txtPrecio.getText());
            Genero genero = Genero.valueOf(
                    panel.cboxGenero.getSelectedItem().toString());
            String descripcion = panel.txtDescripcion.getText();

            if (titulo.length() < 1) {
                JOptionPane.showMessageDialog(panel, "Debe ingresar un nombre.");
                return;
            }
            
            if (autor.length() < 1) {
                JOptionPane.showMessageDialog(panel, "Debe ingresar un nombre.");
                return;
            }

            if (precio <= 0) {
                JOptionPane.showMessageDialog(panel, "Debe ingresar un precio positivo.");
                return;
            }

            if (descripcion.length() < 1) {
                JOptionPane.showMessageDialog(panel, "Debe ingresar una descripcion.");
                return;
            }

            Libro l = new Libro(codigo, titulo, autor, precio, genero, descripcion);

            salida.writeObject("EDITAR");
            salida.writeObject(l);
            salida.flush();

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(panel, "El precio debe ser un valor numerico.");
        } catch (IOException ex) {
            System.out.println("Exception Editar: " + ex.getMessage());
        }
    }

    private void eliminar() {
        try {

            int confirmar = JOptionPane.showConfirmDialog(panel,
                    "Esta seguro de eliminar el producto: "
                    + panel.txtTitulo.getText() + "?",
                    "ELIMINAR",
                    JOptionPane.YES_NO_OPTION);

            if (confirmar == JOptionPane.YES_OPTION) {
                int codigo = Integer.parseInt(panel.txtCodigo.getText());

                salida.writeObject("ELIMINAR");
                salida.writeObject(codigo);
                salida.flush();
            }

        } catch (IOException ex) {
            System.out.println("Exception Eliminar: " + ex.getMessage());
        }
    }

    private void seleccionarProducto() {
        int fila = panel.tabProductos.getSelectedRow();

        if (fila >= 0) {
            Libro l = listaLibros.get(fila);

            panel.txtCodigo.setText(l.getCodigo() + "");
            panel.txtTitulo.setText(l.getTitulo());
            panel.txtAutor.setText(l.getAutor());
            panel.txtPrecio.setText(String.valueOf(l.getPrecio()));
            panel.txtDescripcion.setText(l.getDescripcion());
            panel.cboxGenero.setSelectedItem(l.getGenero().toString());

            panel.btnAgregar.setEnabled(false);
            panel.btnEditar.setEnabled(true);
            panel.btnEliminar.setEnabled(true);
        }
    }

}
