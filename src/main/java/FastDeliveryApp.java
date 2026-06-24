import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * App de escritorio Swing de FastDelivery.
 *
 * Da de alta COMERCIOS y PRODUCTOS (dos tablas relacionadas:
 * Producto.Cod_Co_Ofrece -> Comercio.Cod_Co) y consulta los productos
 * junto con su comercio. La base fastdelivery.db se crea al iniciar.
 */
public class FastDeliveryApp extends JFrame {

    // ---- Pestana "Alta de Comercio" ----
    private final JTextField txtCodCo   = new JTextField();
    private final JTextField txtNomCo   = new JTextField();
    private final JTextField txtDirCo   = new JTextField();
    private final JTextField txtHorCo   = new JTextField();
    private final JComboBox<String> cmbTipoCo =
            new JComboBox<>(new String[]{"restaurante", "farmacia", "supermercado"});

    // ---- Pestana "Alta de Producto" ----
    private final JTextField txtCodPr   = new JTextField();
    private final JTextField txtNomPr   = new JTextField();
    private final JTextField txtDescPr  = new JTextField();
    private final JTextField txtPrecioPr = new JTextField();
    private final JComboBox<String> cmbDispPr =
            new JComboBox<>(new String[]{"disponible", "no disponible"});
    private final JComboBox<ItemComercio> cmbComercio = new JComboBox<>();

    // ---- Pestana "Consultar productos" ----
    private final DefaultTableModel modeloTabla = new DefaultTableModel(
            new Object[]{"Cod. Producto", "Nombre", "Precio", "Disponibilidad", "Comercio"}, 0) {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable tablaProductos = new JTable(modeloTabla);
    private final JTextField txtBuscarPr = new JTextField(20);

    // ---- Pestana "Consultar comercios" (con busqueda) ----
    private final JTextField txtBuscarCo = new JTextField(20);
    private final DefaultTableModel modeloComercios = new DefaultTableModel(
            new Object[]{"Codigo", "Nombre comercial", "Direccion", "Horario", "Tipo"}, 0) {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable tablaComercios = new JTable(modeloComercios);

    private final JTabbedPane tabs = new JTabbedPane();

    public FastDeliveryApp() {
        super("FastDelivery — Carga y consulta");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(720, 480);
        setLocationRelativeTo(null);

        tabs.addTab("Alta de Comercio", crearPanelComercio());
        tabs.addTab("Alta de Producto", crearPanelProducto());
        tabs.addTab("Consultar productos", crearPanelConsulta());
        tabs.addTab("Consultar comercios", crearPanelComercios());

        // Al cambiar de pestana: recargar combo (1), refrescar productos (2)
        // o refrescar comercios (3).
        tabs.addChangeListener(e -> {
            int i = tabs.getSelectedIndex();
            if (i == 1) cargarComercios();
            else if (i == 2) refrescarTabla();
            else if (i == 3) buscarComercios();
        });

        add(tabs);
    }

    // ============================================================
    //  Pestana 1: Alta de Comercio
    // ============================================================
    private JPanel crearPanelComercio() {
        JPanel form = new JPanel(new GridLayout(6, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        form.add(new JLabel("Codigo (*):"));        form.add(txtCodCo);
        form.add(new JLabel("Nombre comercial (*):")); form.add(txtNomCo);
        form.add(new JLabel("Direccion (*):"));      form.add(txtDirCo);
        form.add(new JLabel("Horario:"));            form.add(txtHorCo);
        form.add(new JLabel("Tipo:"));               form.add(cmbTipoCo);

        JButton btnGuardar = new JButton("Guardar comercio");
        btnGuardar.addActionListener(e -> guardarComercio());
        form.add(new JLabel());                      form.add(btnGuardar);

        JPanel cont = new JPanel(new BorderLayout());
        cont.add(form, BorderLayout.NORTH);
        return cont;
    }

    private void guardarComercio() {
        String cod = txtCodCo.getText().trim();
        String nom = txtNomCo.getText().trim();
        String dir = txtDirCo.getText().trim();
        String hor = txtHorCo.getText().trim();
        String tipo = (String) cmbTipoCo.getSelectedItem();

        if (cod.isEmpty() || nom.isEmpty() || dir.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "Codigo, Nombre y Direccion son obligatorios.",
                "Datos incompletos", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String sql = "INSERT INTO Comercio (Cod_Co, NomCom_Co, Dir_Co, Horario_Co, Tipo_Co) "
                   + "VALUES (?, ?, ?, ?, ?)";
        try (Connection con = Conexion.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, cod);
            ps.setString(2, nom);
            ps.setString(3, dir);
            ps.setString(4, hor.isEmpty() ? null : hor);   // opcional -> NULL
            ps.setString(5, tipo);
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "Comercio guardado correctamente.",
                "Exito", JOptionPane.INFORMATION_MESSAGE);
            limpiarComercio();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "No se pudo guardar el comercio.\n"
                + "Posible causa: codigo duplicado o dato invalido.\n\nDetalle: " + e.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void limpiarComercio() {
        txtCodCo.setText("");
        txtNomCo.setText("");
        txtDirCo.setText("");
        txtHorCo.setText("");
        cmbTipoCo.setSelectedIndex(0);
    }

    // ============================================================
    //  Pestana 2: Alta de Producto
    // ============================================================
    private JPanel crearPanelProducto() {
        JPanel form = new JPanel(new GridLayout(7, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        form.add(new JLabel("Codigo (*):"));     form.add(txtCodPr);
        form.add(new JLabel("Nombre (*):"));      form.add(txtNomPr);
        form.add(new JLabel("Descripcion:"));     form.add(txtDescPr);
        form.add(new JLabel("Precio (*):"));      form.add(txtPrecioPr);
        form.add(new JLabel("Disponibilidad:"));  form.add(cmbDispPr);
        form.add(new JLabel("Comercio (*):"));    form.add(cmbComercio);

        JButton btnGuardar = new JButton("Guardar producto");
        btnGuardar.addActionListener(e -> guardarProducto());
        form.add(new JLabel());                   form.add(btnGuardar);

        JPanel cont = new JPanel(new BorderLayout());
        cont.add(form, BorderLayout.NORTH);
        return cont;
    }

    /** Recarga el combo de comercios desde la BD (muestra "Cod - Nombre"). */
    private void cargarComercios() {
        cmbComercio.removeAllItems();
        String sql = "SELECT Cod_Co, NomCom_Co FROM Comercio ORDER BY NomCom_Co";
        try (Connection con = Conexion.conectar();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                cmbComercio.addItem(new ItemComercio(rs.getString("Cod_Co"),
                                                     rs.getString("NomCom_Co")));
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "No se pudieron cargar los comercios.\n" + e.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void guardarProducto() {
        if (cmbComercio.getItemCount() == 0) {
            JOptionPane.showMessageDialog(this,
                "No hay comercios cargados. Primero de alta un comercio.",
                "Sin comercios", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String cod  = txtCodPr.getText().trim();
        String nom  = txtNomPr.getText().trim();
        String desc = txtDescPr.getText().trim();
        String precioTxt = txtPrecioPr.getText().trim();
        String disp = (String) cmbDispPr.getSelectedItem();
        ItemComercio com = (ItemComercio) cmbComercio.getSelectedItem();

        if (cod.isEmpty() || nom.isEmpty() || precioTxt.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "Codigo, Nombre y Precio son obligatorios.",
                "Datos incompletos", JOptionPane.WARNING_MESSAGE);
            return;
        }

        double precio;
        try {
            precio = Double.parseDouble(precioTxt.replace(',', '.'));  // acepta coma o punto
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                "El precio debe ser un numero (ej. 1500 o 1500,50).",
                "Precio invalido", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (precio < 0) {
            JOptionPane.showMessageDialog(this,
                "El precio no puede ser negativo.",
                "Precio invalido", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String sql = "INSERT INTO Producto "
                   + "(Cod_Pr, Nom_Pr, Desc_Pr, Precio_Pr, Disp_Pr, Cod_Co_Ofrece) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection con = Conexion.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, cod);
            ps.setString(2, nom);
            ps.setString(3, desc.isEmpty() ? null : desc);   // opcional -> NULL
            ps.setDouble(4, precio);
            ps.setString(5, disp);
            ps.setString(6, com.cod);
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "Producto guardado correctamente.",
                "Exito", JOptionPane.INFORMATION_MESSAGE);
            limpiarProducto();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "No se pudo guardar el producto.\n"
                + "Posible causa: codigo duplicado, comercio inexistente o dato invalido.\n\n"
                + "Detalle: " + e.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void limpiarProducto() {
        txtCodPr.setText("");
        txtNomPr.setText("");
        txtDescPr.setText("");
        txtPrecioPr.setText("");
        cmbDispPr.setSelectedIndex(0);
    }

    // ============================================================
    //  Pestana 3: Consultar productos (join por coma)
    // ============================================================
    private JPanel crearPanelConsulta() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Barra de busqueda arriba.
        JPanel norte = new JPanel(new FlowLayout(FlowLayout.LEFT));
        norte.add(new JLabel("Buscar:"));
        norte.add(txtBuscarPr);
        JButton btnBuscar = new JButton("Buscar");
        btnBuscar.addActionListener(e -> refrescarTabla());
        JButton btnMostrarTodos = new JButton("Mostrar todos");
        btnMostrarTodos.addActionListener(e -> { txtBuscarPr.setText(""); refrescarTabla(); });
        norte.add(btnBuscar);
        norte.add(btnMostrarTodos);
        panel.add(norte, BorderLayout.NORTH);

        // Enter en el campo tambien dispara la busqueda.
        txtBuscarPr.addActionListener(e -> refrescarTabla());

        panel.add(new JScrollPane(tablaProductos), BorderLayout.CENTER);
        return panel;
    }

    /**
     * Lista los productos con su comercio, filtrando por el texto de la barra.
     * Busca en codigo o nombre del producto, o nombre del comercio (LIKE,
     * sin distinguir mayusculas). Si la barra esta vacia, muestra todos.
     */
    private void refrescarTabla() {
        modeloTabla.setRowCount(0);
        String filtro = txtBuscarPr.getText().trim();
        String like = "%" + filtro + "%";

        String sql =
            "SELECT P.Cod_Pr, P.Nom_Pr, P.Precio_Pr, P.Disp_Pr, C.NomCom_Co "
          + "FROM Producto P, Comercio C "
          + "WHERE P.Cod_Co_Ofrece = C.Cod_Co "
          + "  AND (P.Cod_Pr LIKE ? OR P.Nom_Pr LIKE ? OR C.NomCom_Co LIKE ?) "
          + "ORDER BY C.NomCom_Co, P.Nom_Pr";
        try (Connection con = Conexion.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    modeloTabla.addRow(new Object[]{
                        rs.getString("Cod_Pr"),
                        rs.getString("Nom_Pr"),
                        rs.getDouble("Precio_Pr"),
                        rs.getString("Disp_Pr"),
                        rs.getString("NomCom_Co")
                    });
                }
            }
            if (modeloTabla.getRowCount() == 0 && !filtro.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                    "No se encontraron productos para \"" + filtro + "\".",
                    "Sin resultados", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "No se pudo consultar los productos.\n" + e.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ============================================================
    //  Pestana 4: Consultar comercios (con barra de busqueda)
    // ============================================================
    private JPanel crearPanelComercios() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Barra de busqueda arriba.
        JPanel norte = new JPanel(new FlowLayout(FlowLayout.LEFT));
        norte.add(new JLabel("Buscar:"));
        norte.add(txtBuscarCo);
        JButton btnBuscar = new JButton("Buscar");
        btnBuscar.addActionListener(e -> buscarComercios());
        JButton btnMostrarTodos = new JButton("Mostrar todos");
        btnMostrarTodos.addActionListener(e -> { txtBuscarCo.setText(""); buscarComercios(); });
        norte.add(btnBuscar);
        norte.add(btnMostrarTodos);
        panel.add(norte, BorderLayout.NORTH);

        // Enter en el campo tambien dispara la busqueda.
        txtBuscarCo.addActionListener(e -> buscarComercios());

        panel.add(new JScrollPane(tablaComercios), BorderLayout.CENTER);
        return panel;
    }

    /**
     * Lista los comercios filtrando por el texto de la barra de busqueda.
     * Busca en codigo, nombre comercial o tipo (LIKE, sin distinguir mayusculas).
     * Si la barra esta vacia, muestra todos.
     */
    private void buscarComercios() {
        modeloComercios.setRowCount(0);
        String filtro = txtBuscarCo.getText().trim();
        String like = "%" + filtro + "%";

        String sql =
            "SELECT Cod_Co, NomCom_Co, Dir_Co, Horario_Co, Tipo_Co "
          + "FROM Comercio "
          + "WHERE Cod_Co LIKE ? OR NomCom_Co LIKE ? OR Tipo_Co LIKE ? "
          + "ORDER BY NomCom_Co";
        try (Connection con = Conexion.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    modeloComercios.addRow(new Object[]{
                        rs.getString("Cod_Co"),
                        rs.getString("NomCom_Co"),
                        rs.getString("Dir_Co"),
                        rs.getString("Horario_Co"),   // puede ser NULL
                        rs.getString("Tipo_Co")
                    });
                }
            }
            if (modeloComercios.getRowCount() == 0 && !filtro.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                    "No se encontraron comercios para \"" + filtro + "\".",
                    "Sin resultados", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "No se pudo consultar los comercios.\n" + e.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ============================================================
    //  Item del combo de comercios: guarda Cod_Co, muestra "cod - nombre".
    // ============================================================
    private static class ItemComercio {
        final String cod;
        final String nombre;
        ItemComercio(String cod, String nombre) { this.cod = cod; this.nombre = nombre; }
        @Override public String toString() { return cod + " - " + nombre; }
    }

    // ============================================================
    //  main
    // ============================================================
    public static void main(String[] args) {
        Conexion.inicializarBD();
        SwingUtilities.invokeLater(() -> new FastDeliveryApp().setVisible(true));
    }
}
