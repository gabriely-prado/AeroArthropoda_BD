import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.sql.*;

public class SistemaAeroFormigaXP extends JFrame {

    // Classe auxiliar para guardar o ID, o nome e o caminho da foto dentro dos JComboBox
    static class ItemCombo {
        int id;
        String texto;
        String fotoUrl;

        public ItemCombo(int id, String texto) {
            this.id = id;
            this.texto = texto;
            this.fotoUrl = null;
        }

        public ItemCombo(int id, String texto, String fotoUrl) {
            this.id = id;
            this.texto = texto;
            this.fotoUrl = fotoUrl;
        }

        @Override
        public String toString() {
            return id + " - " + texto;
        }
    }

    public SistemaAeroFormigaXP() {
        setTitle("AeroArthropoda SBD - Sistema de Cadastro XP (Regras de Negócio)");
        setSize(900, 620);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // Cabeçalho azul no topo da janela
        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT));
        header.setBackground(new Color(0, 84, 227));
        JLabel lblTitulo = new JLabel("  AeroArthropoda - Terminal Integrado de Banco de Dados");
        lblTitulo.setForeground(Color.WHITE);
        lblTitulo.setFont(new Font("Tahoma", Font.BOLD, 14));
        header.add(lblTitulo);
        add(header, BorderLayout.NORTH);

        // Criação das abas do sistema
        // Criação das abas do sistema
        JTabbedPane abas = new JTabbedPane();
        abas.addTab(" Aviões", criarPainelAviao());
        abas.addTab(" Tripulantes", criarPainelTripulante());
        abas.addTab(" Formigas", criarPainelFormiga());
        abas.addTab(" Voos", criarPainelVoo());
        abas.addTab(" Embarque", criarPainelEmbarque());
        abas.addTab(" Bagagens", criarPainelBagagem());
        abas.addTab(" Rivalidades", criarPainelRivalidade());
        add(abas, BorderLayout.CENTER);
    }

    // ==================== MÉTODOS AUXILIARES ====================

    private void carregarCombo(JComboBox<ItemCombo> combo, String sql) {
        combo.removeAllItems();
        try (Connection conn = Conexao.conectar();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            int numColunas = rs.getMetaData().getColumnCount();
            while (rs.next()) {
                int id = rs.getInt(1);
                String texto = rs.getString(2);
                String fotoUrl = null;
                if (numColunas >= 3) {
                    fotoUrl = rs.getString(3);
                }
                combo.addItem(new ItemCombo(id, texto, fotoUrl));
            }
        } catch (Exception ex) {
            // Se não houver conexão ou tabela vazia, mantém o combo vazio
        }
    }

    private void selecionarItemCombo(JComboBox<ItemCombo> combo, int idProcurado) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).id == idProcurado) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private DefaultTableModel criarModeloTabela(String[] colunas) {
        return new DefaultTableModel(colunas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Impede edição direta na tabela
            }
        };
    }

    private void esconderColuna(JTable tabela, int indice) {
        tabela.getColumnModel().getColumn(indice).setMinWidth(0);
        tabela.getColumnModel().getColumn(indice).setMaxWidth(0);
        tabela.getColumnModel().getColumn(indice).setWidth(0);
    }

    private void travarCampoId(JTextField campo, boolean travar) {
        campo.setEditable(!travar);
        if (travar) {
            campo.setBackground(new Color(230, 230, 230));
        } else {
            campo.setBackground(Color.WHITE);
        }
    }

    private void atualizarFoto(JLabel lblFoto, ItemCombo item) {
        if (item == null) {
            return;
        }

        // Tenta carregar pela URL salva no banco
        if (item.fotoUrl != null) {
            String[] prefixos = {"", "src/"};
            for (String prefixo : prefixos) {
                File arquivo = new File(prefixo + item.fotoUrl);
                if (arquivo.exists()) {
                    ImageIcon icon = new ImageIcon(arquivo.getAbsolutePath());
                    Image img = icon.getImage().getScaledInstance(130, 130, Image.SCALE_SMOOTH);
                    lblFoto.setIcon(new ImageIcon(img));
                    lblFoto.setText("");
                    return;
                }
            }
        }

        // Caso não encontre pela URL, procura pelo ID na pasta imagens/
        String[] pastas = {"", "imagens/", "src/imagens/"};
        String[] extensoes = {".png", ".jpg", ".jpeg"};
        for (String pasta : pastas) {
            for (String ext : extensoes) {
                File arquivo = new File(pasta + item.id + ext);
                if (arquivo.exists()) {
                    ImageIcon icon = new ImageIcon(arquivo.getAbsolutePath());
                    Image img = icon.getImage().getScaledInstance(130, 130, Image.SCALE_SMOOTH);
                    lblFoto.setIcon(new ImageIcon(img));
                    lblFoto.setText("");
                    return;
                }
            }
        }

        lblFoto.setIcon(null);
        lblFoto.setText("<html><center>Sem foto<br>(imagens/" + item.id + ".png)</center></html>");
    }

    private boolean aviaoEmManutencao(Connection conn, int idAviao) throws SQLException {
        String sql = "SELECT a_status FROM AVIAO WHERE id_aviao = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, idAviao);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                String status = rs.getString("a_status");
                return "Em manutenção".equalsIgnoreCase(status);
            }
        }
        return false;
    }

    private boolean validarAssento(Connection conn, int idVoo, int idFormiga, int assento, boolean ehAtualizacao) throws SQLException {
        // 1. Verifica capacidade do avião e intervalo do assento
        String sqlCap = "SELECT a.cap_passageiro, (SELECT COUNT(*) FROM EMBARCA WHERE id_voo = v.id_voo) AS ocupados "
                + "FROM VOO v JOIN AVIAO a ON v.id_aviao = a.id_aviao WHERE v.id_voo = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sqlCap)) {
            stmt.setInt(1, idVoo);
            ResultSet rs = stmt.executeQuery();
            if (!rs.next()) {
                JOptionPane.showMessageDialog(this, "Voo não encontrado!", "Erro", JOptionPane.ERROR_MESSAGE);
                return false;
            }
            int capacidade = rs.getInt("cap_passageiro");
            int ocupados = rs.getInt("ocupados");

            if (assento < 1 || assento > capacidade) {
                JOptionPane.showMessageDialog(this, "O assento deve estar entre 1 e " + capacidade + "!", "Erro", JOptionPane.ERROR_MESSAGE);
                return false;
            }
            if (!ehAtualizacao && ocupados >= capacidade) {
                JOptionPane.showMessageDialog(this, "RN8: Voo lotado! Capacidade máxima: " + capacidade + " passageiros.", "Voo Lotado", JOptionPane.WARNING_MESSAGE);
                return false;
            }
        }

        // 2. Verifica se o assento já está ocupado por outra formiga
        String sqlOcupado = "SELECT f.Fnome FROM EMBARCA em JOIN FORMIGA f ON em.id_formiga = f.id_formiga "
                + "WHERE em.id_voo = ? AND em.assento = ?";
        if (ehAtualizacao) {
            sqlOcupado += " AND em.id_formiga <> ?";
        }

        try (PreparedStatement stmt = conn.prepareStatement(sqlOcupado)) {
            stmt.setInt(1, idVoo);
            stmt.setInt(2, assento);
            if (ehAtualizacao) {
                stmt.setInt(3, idFormiga);
            }
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                JOptionPane.showMessageDialog(this, "O assento " + assento + " já está ocupado por: " + rs.getString("Fnome"), "Assento Ocupado", JOptionPane.ERROR_MESSAGE);
                return false;
            }
        }
        return true;
    }

    // ==================== ABA 1: AVIÕES ====================
    private JPanel criarPainelAviao() {
        JPanel painel = new JPanel(new BorderLayout(10, 10));
        painel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JTextField txtId = new JTextField();
        JTextField txtModelo = new JTextField();
        JTextField txtCap = new JTextField();
        JComboBox<String> cbStatus = new JComboBox<>(new String[]{"Disponível", "Escalado", "Em manutenção"});

        JButton btnSalvar = new JButton("Cadastrar");
        JButton btnListar = new JButton("Listar");
        JButton btnAtualizar = new JButton("Atualizar");
        JButton btnRemover = new JButton("Remover");
        JButton btnLimpar = new JButton("Novo / Limpar");

        JPanel form = new JPanel(new BorderLayout(5, 8));
        form.setBorder(new TitledBorder("Gerenciar Aviões de Papel"));

        JPanel campos = new JPanel(new GridLayout(4, 2, 8, 6));
        campos.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        campos.add(new JLabel("ID Avião:"));
        campos.add(txtId);
        campos.add(new JLabel("Modelo (ex: Dardo A4):"));
        campos.add(txtModelo);
        campos.add(new JLabel("Capacidade Passageiros:"));
        campos.add(txtCap);
        campos.add(new JLabel("Status:"));
        campos.add(cbStatus);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 2));
        botoes.add(btnSalvar);
        botoes.add(btnListar);
        botoes.add(btnAtualizar);
        botoes.add(btnRemover);
        botoes.add(btnLimpar);

        form.add(campos, BorderLayout.CENTER);
        form.add(botoes, BorderLayout.SOUTH);

        DefaultTableModel modelo = criarModeloTabela(new String[]{"ID Avião", "Modelo", "Capacidade", "Status"});
        JTable tabela = new JTable(modelo);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        tabela.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tabela.getSelectedRow() != -1) {
                int r = tabela.getSelectedRow();
                txtId.setText(modelo.getValueAt(r, 0).toString());
                txtModelo.setText(modelo.getValueAt(r, 1).toString());
                txtCap.setText(modelo.getValueAt(r, 2).toString());
                cbStatus.setSelectedItem(modelo.getValueAt(r, 3).toString());
                travarCampoId(txtId, true);
            }
        });

        btnLimpar.addActionListener(e -> {
            tabela.clearSelection();
            txtId.setText("");
            txtModelo.setText("");
            txtCap.setText("");
            cbStatus.setSelectedIndex(0);
            travarCampoId(txtId, false);
        });

        btnListar.addActionListener(e -> {
            modelo.setRowCount(0);
            String sql = "SELECT * FROM AVIAO ORDER BY id_aviao";
            try (Connection conn = Conexao.conectar();
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) {
                    modelo.addRow(new Object[]{
                        rs.getInt("id_aviao"),
                        rs.getString("modelo"),
                        rs.getInt("cap_passageiro"),
                        rs.getString("a_status")
                    });
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao listar: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnSalvar.addActionListener(e -> {
            String sql = "INSERT INTO AVIAO (id_aviao, modelo, cap_passageiro, a_status) VALUES (?, ?, ?, ?)";
            try (Connection conn = Conexao.conectar();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, Integer.parseInt(txtId.getText().trim()));
                stmt.setString(2, txtModelo.getText());
                stmt.setInt(3, Integer.parseInt(txtCap.getText().trim()));
                stmt.setString(4, cbStatus.getSelectedItem().toString());
                stmt.executeUpdate();

                JOptionPane.showMessageDialog(this, "Avião cadastrado!");
                btnListar.doClick();
                btnLimpar.doClick();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao cadastrar: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnAtualizar.addActionListener(e -> {
            String sql = "UPDATE AVIAO SET modelo = ?, cap_passageiro = ?, a_status = ? WHERE id_aviao = ?";
            try (Connection conn = Conexao.conectar();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, txtModelo.getText());
                stmt.setInt(2, Integer.parseInt(txtCap.getText().trim()));
                stmt.setString(3, cbStatus.getSelectedItem().toString());
                stmt.setInt(4, Integer.parseInt(txtId.getText().trim()));

                if (stmt.executeUpdate() > 0) {
                    JOptionPane.showMessageDialog(this, "Avião atualizado!");
                    btnListar.doClick();
                    btnLimpar.doClick();
                } else {
                    JOptionPane.showMessageDialog(this, "ID não encontrado.");
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao atualizar: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnRemover.addActionListener(e -> {
            int opcao = JOptionPane.showConfirmDialog(this, "Remover este avião?", "Confirmar", JOptionPane.YES_NO_OPTION);
            if (opcao != JOptionPane.YES_OPTION) {
                return;
            }
            String sql = "DELETE FROM AVIAO WHERE id_aviao = ?";
            try (Connection conn = Conexao.conectar();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, Integer.parseInt(txtId.getText().trim()));
                if (stmt.executeUpdate() > 0) {
                    JOptionPane.showMessageDialog(this, "Avião removido!");
                    btnListar.doClick();
                    btnLimpar.doClick();
                } else {
                    JOptionPane.showMessageDialog(this, "ID não encontrado.");
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao remover: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        painel.add(form, BorderLayout.NORTH);
        painel.add(new JScrollPane(tabela), BorderLayout.CENTER);
        return painel;
    }

    // ==================== ABA 2: TRIPULANTES ====================
    private JPanel criarPainelTripulante() {
        JPanel painel = new JPanel(new BorderLayout(10, 10));
        painel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JTextField txtId = new JTextField();
        JTextField txtNome = new JTextField();
        JTextField txtValidade = new JTextField("2027-12-31");
        JComboBox<ItemCombo> cbEspecie = new JComboBox<>();

        JLabel lblFoto = new JLabel("Foto da Espécie", SwingConstants.CENTER);
        lblFoto.setPreferredSize(new Dimension(150, 150));
        lblFoto.setBorder(new TitledBorder("Espécie"));

        carregarCombo(cbEspecie, "SELECT id_especie, nome, foto_url FROM ESPECIE WHERE categoria <> 'Formiga' ORDER BY id_especie");
        atualizarFoto(lblFoto, (ItemCombo) cbEspecie.getSelectedItem());
        cbEspecie.addActionListener(e -> atualizarFoto(lblFoto, (ItemCombo) cbEspecie.getSelectedItem()));

        JButton btnSalvar = new JButton("Cadastrar");
        JButton btnListar = new JButton("Listar");
        JButton btnAtualizar = new JButton("Atualizar");
        JButton btnRemover = new JButton("Remover");
        JButton btnLimpar = new JButton("Novo / Limpar");

        JPanel form = new JPanel(new BorderLayout(5, 8));
        form.setBorder(new TitledBorder("Gerenciar Tripulantes Alados"));

        JPanel campos = new JPanel(new GridLayout(4, 2, 8, 6));
        campos.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        campos.add(new JLabel("ID Tripulante:"));
        campos.add(txtId);
        campos.add(new JLabel("Nome:"));
        campos.add(txtNome);
        campos.add(new JLabel("Validade Licença (AAAA-MM-DD):"));
        campos.add(txtValidade);
        campos.add(new JLabel("Espécie (com asa):"));
        campos.add(cbEspecie);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 2));
        botoes.add(btnSalvar);
        botoes.add(btnListar);
        botoes.add(btnAtualizar);
        botoes.add(btnRemover);
        botoes.add(btnLimpar);

        form.add(campos, BorderLayout.CENTER);
        form.add(botoes, BorderLayout.SOUTH);

        JPanel topo = new JPanel(new BorderLayout(10, 10));
        topo.add(form, BorderLayout.CENTER);
        topo.add(lblFoto, BorderLayout.EAST);

        DefaultTableModel modelo = criarModeloTabela(new String[]{"ID", "Nome", "Validade Licença", "Espécie", "ID Espécie"});
        JTable tabela = new JTable(modelo);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        esconderColuna(tabela, 4);

        tabela.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tabela.getSelectedRow() != -1) {
                int r = tabela.getSelectedRow();
                txtId.setText(modelo.getValueAt(r, 0).toString());
                txtNome.setText(modelo.getValueAt(r, 1).toString());
                txtValidade.setText(modelo.getValueAt(r, 2).toString());
                selecionarItemCombo(cbEspecie, Integer.parseInt(modelo.getValueAt(r, 4).toString()));
                travarCampoId(txtId, true);
            }
        });

        btnLimpar.addActionListener(e -> {
            tabela.clearSelection();
            txtId.setText("");
            txtNome.setText("");
            txtValidade.setText("2027-12-31");
            travarCampoId(txtId, false);
        });

        btnListar.addActionListener(e -> {
            modelo.setRowCount(0);
            String sql = "SELECT t.*, e.nome AS esp FROM TRIPULANTES t JOIN ESPECIE e ON t.id_especie = e.id_especie ORDER BY t.id_tripulante";
            try (Connection conn = Conexao.conectar();
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) {
                    modelo.addRow(new Object[]{
                        rs.getInt("id_tripulante"),
                        rs.getString("Tnome"),
                        rs.getDate("vali_licenca").toString(),
                        rs.getString("esp"),
                        rs.getInt("id_especie")
                    });
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao listar: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnSalvar.addActionListener(e -> {
            String sql = "INSERT INTO TRIPULANTES (id_tripulante, Tnome, vali_licenca, id_especie) VALUES (?, ?, ?, ?)";
            try (Connection conn = Conexao.conectar();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                ItemCombo esp = (ItemCombo) cbEspecie.getSelectedItem();
                stmt.setInt(1, Integer.parseInt(txtId.getText().trim()));
                stmt.setString(2, txtNome.getText());
                stmt.setDate(3, Date.valueOf(txtValidade.getText().trim()));
                stmt.setInt(4, esp.id);
                stmt.executeUpdate();

                JOptionPane.showMessageDialog(this, "Tripulante cadastrado!");
                btnListar.doClick();
                btnLimpar.doClick();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao cadastrar: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnAtualizar.addActionListener(e -> {
            String sql = "UPDATE TRIPULANTES SET Tnome = ?, vali_licenca = ?, id_especie = ? WHERE id_tripulante = ?";
            try (Connection conn = Conexao.conectar();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                ItemCombo esp = (ItemCombo) cbEspecie.getSelectedItem();
                stmt.setString(1, txtNome.getText());
                stmt.setDate(2, Date.valueOf(txtValidade.getText().trim()));
                stmt.setInt(3, esp.id);
                stmt.setInt(4, Integer.parseInt(txtId.getText().trim()));

                if (stmt.executeUpdate() > 0) {
                    JOptionPane.showMessageDialog(this, "Tripulante atualizado!");
                    btnListar.doClick();
                    btnLimpar.doClick();
                } else {
                    JOptionPane.showMessageDialog(this, "ID não encontrado.");
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao atualizar: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnRemover.addActionListener(e -> {
            int opcao = JOptionPane.showConfirmDialog(this, "Remover este tripulante?", "Confirmar", JOptionPane.YES_NO_OPTION);
            if (opcao != JOptionPane.YES_OPTION) {
                return;
            }
            String sql = "DELETE FROM TRIPULANTES WHERE id_tripulante = ?";
            try (Connection conn = Conexao.conectar();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, Integer.parseInt(txtId.getText().trim()));
                if (stmt.executeUpdate() > 0) {
                    JOptionPane.showMessageDialog(this, "Tripulante removido!");
                    btnListar.doClick();
                    btnLimpar.doClick();
                } else {
                    JOptionPane.showMessageDialog(this, "ID não encontrado.");
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao remover: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        painel.add(topo, BorderLayout.NORTH);
        painel.add(new JScrollPane(tabela), BorderLayout.CENTER);
        return painel;
    }

    // ==================== ABA 3: FORMIGAS ====================
    private JPanel criarPainelFormiga() {
        JPanel painel = new JPanel(new BorderLayout(10, 10));
        painel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JTextField txtId = new JTextField();
        JTextField txtNome = new JTextField();
        JTextField txtTamanho = new JTextField();
        JTextField txtTipo = new JTextField();
        JComboBox<ItemCombo> cbEspecie = new JComboBox<>();

        JLabel lblFoto = new JLabel("Foto da Espécie", SwingConstants.CENTER);
        lblFoto.setPreferredSize(new Dimension(150, 150));
        lblFoto.setBorder(new TitledBorder("Espécie"));

        carregarCombo(cbEspecie, "SELECT id_especie, nome, foto_url FROM ESPECIE WHERE categoria = 'Formiga' ORDER BY id_especie");
        atualizarFoto(lblFoto, (ItemCombo) cbEspecie.getSelectedItem());
        cbEspecie.addActionListener(e -> atualizarFoto(lblFoto, (ItemCombo) cbEspecie.getSelectedItem()));

        JButton btnSalvar = new JButton("Cadastrar");
        JButton btnListar = new JButton("Listar");
        JButton btnAtualizar = new JButton("Atualizar");
        JButton btnRemover = new JButton("Remover");
        JButton btnLimpar = new JButton("Novo / Limpar");

        JPanel form = new JPanel(new BorderLayout(5, 8));
        form.setBorder(new TitledBorder("Gerenciar Clientes (Formigas)"));

        JPanel campos = new JPanel(new GridLayout(5, 2, 8, 6));
        campos.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        campos.add(new JLabel("ID Formiga:"));
        campos.add(txtId);
        campos.add(new JLabel("Nome Popular:"));
        campos.add(txtNome);
        campos.add(new JLabel("Tamanho (mm):"));
        campos.add(txtTamanho);
        campos.add(new JLabel("Função/Tipo:"));
        campos.add(txtTipo);
        campos.add(new JLabel("Espécie:"));
        campos.add(cbEspecie);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 2));
        botoes.add(btnSalvar);
        botoes.add(btnListar);
        botoes.add(btnAtualizar);
        botoes.add(btnRemover);
        botoes.add(btnLimpar);

        form.add(campos, BorderLayout.CENTER);
        form.add(botoes, BorderLayout.SOUTH);

        JPanel topo = new JPanel(new BorderLayout(10, 10));
        topo.add(form, BorderLayout.CENTER);
        topo.add(lblFoto, BorderLayout.EAST);

        DefaultTableModel modelo = criarModeloTabela(new String[]{"ID", "Nome Popular", "Tamanho (mm)", "Tipo", "Espécie", "ID Espécie"});
        JTable tabela = new JTable(modelo);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        esconderColuna(tabela, 5);

        tabela.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tabela.getSelectedRow() != -1) {
                int r = tabela.getSelectedRow();
                txtId.setText(modelo.getValueAt(r, 0).toString());
                txtNome.setText(modelo.getValueAt(r, 1).toString());
                txtTamanho.setText(modelo.getValueAt(r, 2).toString());
                txtTipo.setText(modelo.getValueAt(r, 3).toString());
                selecionarItemCombo(cbEspecie, Integer.parseInt(modelo.getValueAt(r, 5).toString()));
                travarCampoId(txtId, true);
            }
        });

        btnLimpar.addActionListener(e -> {
            tabela.clearSelection();
            txtId.setText("");
            txtNome.setText("");
            txtTamanho.setText("");
            txtTipo.setText("");
            travarCampoId(txtId, false);
        });

        btnListar.addActionListener(e -> {
            modelo.setRowCount(0);
            String sql = "SELECT f.*, e.nome AS esp FROM FORMIGA f JOIN ESPECIE e ON f.id_especie = e.id_especie ORDER BY f.id_formiga";
            try (Connection conn = Conexao.conectar();
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) {
                    modelo.addRow(new Object[]{
                        rs.getInt("id_formiga"),
                        rs.getString("Fnome"),
                        rs.getFloat("tamanho_mm"),
                        rs.getString("tipo"),
                        rs.getString("esp"),
                        rs.getInt("id_especie")
                    });
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao listar: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnSalvar.addActionListener(e -> {
            String sql = "INSERT INTO FORMIGA (id_formiga, Fnome, tamanho_mm, tipo, id_especie) VALUES (?, ?, ?, ?, ?)";
            try (Connection conn = Conexao.conectar();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                ItemCombo esp = (ItemCombo) cbEspecie.getSelectedItem();
                stmt.setInt(1, Integer.parseInt(txtId.getText().trim()));
                stmt.setString(2, txtNome.getText());
                stmt.setFloat(3, Float.parseFloat(txtTamanho.getText().trim()));
                stmt.setString(4, txtTipo.getText());
                stmt.setInt(5, esp.id);
                stmt.executeUpdate();

                JOptionPane.showMessageDialog(this, "Formiga cadastrada!");
                btnListar.doClick();
                btnLimpar.doClick();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao cadastrar: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnAtualizar.addActionListener(e -> {
            String sql = "UPDATE FORMIGA SET Fnome = ?, tamanho_mm = ?, tipo = ?, id_especie = ? WHERE id_formiga = ?";
            try (Connection conn = Conexao.conectar();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                ItemCombo esp = (ItemCombo) cbEspecie.getSelectedItem();
                stmt.setString(1, txtNome.getText());
                stmt.setFloat(2, Float.parseFloat(txtTamanho.getText().trim()));
                stmt.setString(3, txtTipo.getText());
                stmt.setInt(4, esp.id);
                stmt.setInt(5, Integer.parseInt(txtId.getText().trim()));

                if (stmt.executeUpdate() > 0) {
                    JOptionPane.showMessageDialog(this, "Formiga atualizada!");
                    btnListar.doClick();
                    btnLimpar.doClick();
                } else {
                    JOptionPane.showMessageDialog(this, "ID não encontrado.");
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao atualizar: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnRemover.addActionListener(e -> {
            int opcao = JOptionPane.showConfirmDialog(this, "Remover este cliente?", "Confirmar", JOptionPane.YES_NO_OPTION);
            if (opcao != JOptionPane.YES_OPTION) {
                return;
            }
            String sql = "DELETE FROM FORMIGA WHERE id_formiga = ?";
            try (Connection conn = Conexao.conectar();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, Integer.parseInt(txtId.getText().trim()));
                if (stmt.executeUpdate() > 0) {
                    JOptionPane.showMessageDialog(this, "Formiga removida!");
                    btnListar.doClick();
                    btnLimpar.doClick();
                } else {
                    JOptionPane.showMessageDialog(this, "ID não encontrado.");
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao remover: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        painel.add(topo, BorderLayout.NORTH);
        painel.add(new JScrollPane(tabela), BorderLayout.CENTER);
        return painel;
    }

    // ==================== ABA 4: VOOS & ESCALA ====================
    private JPanel criarPainelVoo() {
        JPanel painel = new JPanel(new BorderLayout(10, 10));
        painel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JTextField txtId = new JTextField();
        JTextField txtPartida = new JTextField("2026-12-12 09:00:00");
        JTextField txtOrigem = new JTextField("Cozinha");
        JTextField txtDestino = new JTextField("Sala de Estar");
        JTextField txtDistancia = new JTextField("7500.0");
        JComboBox<String> cbStatus = new JComboBox<>(new String[]{"Aguardando", "Agendado", "Em rota", "Cancelado"});
        JComboBox<ItemCombo> cbAviao = new JComboBox<>();
        JComboBox<ItemCombo> cbTripulante = new JComboBox<>();
        JComboBox<String> cbFuncao = new JComboBox<>(new String[]{"Piloto", "Aeromoça"});

        carregarCombo(cbAviao, "SELECT id_aviao, modelo || ' (' || a_status || ')' FROM AVIAO ORDER BY id_aviao");
        carregarCombo(cbTripulante, "SELECT id_tripulante, Tnome FROM TRIPULANTES ORDER BY id_tripulante");

        // Atualiza a lista de tripulantes automaticamente ao abrir o menu suspenso
        cbTripulante.addPopupMenuListener(new javax.swing.event.PopupMenuListener() {
            @Override
            public void popupMenuWillBecomeVisible(javax.swing.event.PopupMenuEvent e) {
                ItemCombo selecionado = (ItemCombo) cbTripulante.getSelectedItem();
                carregarCombo(cbTripulante, "SELECT id_tripulante, Tnome FROM TRIPULANTES ORDER BY id_tripulante");
                if (selecionado != null) {
                    selecionarItemCombo(cbTripulante, selecionado.id);
                }
            }
            @Override public void popupMenuWillBecomeInvisible(javax.swing.event.PopupMenuEvent e) {}
            @Override public void popupMenuCanceled(javax.swing.event.PopupMenuEvent e) {}
        });

        JButton btnSalvar = new JButton("Cadastrar Voo");
        JButton btnListar = new JButton("Listar Voos");
        JButton btnAtualizar = new JButton("Atualizar Voo");
        JButton btnRemover = new JButton("Remover Voo");
        JButton btnLimpar = new JButton("Novo / Limpar");
        JButton btnEscalar = new JButton("Escalar Tripulante");

        JPanel form = new JPanel(new BorderLayout(5, 8));
        form.setBorder(new TitledBorder("Novo Voo Doméstico"));

        JPanel campos = new JPanel(new GridLayout(4, 4, 8, 6));
        campos.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        campos.add(new JLabel("ID Voo:"));
        campos.add(txtId);
        campos.add(new JLabel("Partida (AAAA-MM-DD HH:MM:SS):"));
        campos.add(txtPartida);
        campos.add(new JLabel("Cômodo Origem:"));
        campos.add(txtOrigem);
        campos.add(new JLabel("Cômodo Destino:"));
        campos.add(txtDestino);
        campos.add(new JLabel("Distância (mm):"));
        campos.add(txtDistancia);
        campos.add(new JLabel("Status:"));
        campos.add(cbStatus);
        campos.add(new JLabel("Avião de Papel:"));
        campos.add(cbAviao);
        campos.add(new JLabel(""));
        campos.add(new JLabel(""));

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 2));
        botoes.add(btnSalvar);
        botoes.add(btnListar);
        botoes.add(btnAtualizar);
        botoes.add(btnRemover);
        botoes.add(btnLimpar);

        form.add(campos, BorderLayout.CENTER);
        form.add(botoes, BorderLayout.SOUTH);

        JPanel pnlEscControles = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        pnlEscControles.add(new JLabel("Tripulante:"));
        pnlEscControles.add(cbTripulante);
        pnlEscControles.add(new JLabel("Função:"));
        pnlEscControles.add(cbFuncao);
        pnlEscControles.add(btnEscalar);

        JLabel lblTripAtual = new JLabel("  Escalados: selecione um voo na tabela");
        lblTripAtual.setFont(new Font("Tahoma", Font.ITALIC, 11));
        lblTripAtual.setBorder(BorderFactory.createEmptyBorder(2, 4, 4, 4));

        JPanel pnlEscala = new JPanel(new BorderLayout(0, 2));
        pnlEscala.setBorder(new TitledBorder("Escalar Tripulante no Voo selecionado"));
        pnlEscala.add(pnlEscControles, BorderLayout.NORTH);
        pnlEscala.add(lblTripAtual, BorderLayout.SOUTH);

        JPanel topo = new JPanel(new BorderLayout(5, 6));
        topo.add(form, BorderLayout.CENTER);
        topo.add(pnlEscala, BorderLayout.SOUTH);

        DefaultTableModel modelo = criarModeloTabela(new String[]{
            "ID Voo", "Partida", "Origem", "Destino", "Distância (mm)", "Status", "Avião", "Tripulação Escalada", "ID Avião"
        });
        JTable tabela = new JTable(modelo);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        esconderColuna(tabela, 8);

        tabela.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tabela.getSelectedRow() != -1) {
                int r = tabela.getSelectedRow();
                txtId.setText(modelo.getValueAt(r, 0).toString());
                txtPartida.setText(modelo.getValueAt(r, 1).toString());
                txtOrigem.setText(modelo.getValueAt(r, 2).toString());
                txtDestino.setText(modelo.getValueAt(r, 3).toString());
                txtDistancia.setText(modelo.getValueAt(r, 4).toString());
                cbStatus.setSelectedItem(modelo.getValueAt(r, 5).toString());
                selecionarItemCombo(cbAviao, Integer.parseInt(modelo.getValueAt(r, 8).toString()));
                travarCampoId(txtId, true);
                lblTripAtual.setText("  Escalados: " + modelo.getValueAt(r, 7).toString());
            }
        });

        btnLimpar.addActionListener(e -> {
            tabela.clearSelection();
            txtId.setText("");
            txtPartida.setText("2026-12-12 09:00:00");
            txtOrigem.setText("");
            txtDestino.setText("");
            txtDistancia.setText("");
            cbStatus.setSelectedIndex(0);
            travarCampoId(txtId, false);
            lblTripAtual.setText("  Escalados: selecione um voo na tabela");
        });

        btnListar.addActionListener(e -> {
            carregarCombo(cbAviao, "SELECT id_aviao, modelo || ' (' || a_status || ')' FROM AVIAO ORDER BY id_aviao");
            carregarCombo(cbTripulante, "SELECT id_tripulante, Tnome FROM TRIPULANTES ORDER BY id_tripulante");
            modelo.setRowCount(0);

            String sql = "SELECT v.id_voo, TO_CHAR(v.dh_partida, 'YYYY-MM-DD HH24:MI:SS') AS dt, v.local_origem, v.local_destino, "
                    + "v.distancia_mm, v.v_status, a.modelo, "
                    + "COALESCE(STRING_AGG(t.Tnome || ' (' || p.funcao || ')', ', '), 'Sem tripulação') AS trip, v.id_aviao "
                    + "FROM VOO v "
                    + "JOIN AVIAO a ON v.id_aviao = a.id_aviao "
                    + "LEFT JOIN PARTICIPA p ON p.id_voo = v.id_voo "
                    + "LEFT JOIN TRIPULANTES t ON t.id_tripulante = p.id_tripulante "
                    + "GROUP BY v.id_voo, a.modelo "
                    + "ORDER BY v.id_voo";

            try (Connection conn = Conexao.conectar();
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) {
                    modelo.addRow(new Object[]{
                        rs.getInt("id_voo"),
                        rs.getString("dt"),
                        rs.getString("local_origem"),
                        rs.getString("local_destino"),
                        rs.getFloat("distancia_mm"),
                        rs.getString("v_status"),
                        rs.getString("modelo"),
                        rs.getString("trip"),
                        rs.getInt("id_aviao")
                    });
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao listar: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnSalvar.addActionListener(e -> {
            if (txtOrigem.getText().trim().equalsIgnoreCase(txtDestino.getText().trim())) {
                JOptionPane.showMessageDialog(this, "RN9: Origem e destino devem ser diferentes!", "Regra de Negócio", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if ("Agendado".equals(cbStatus.getSelectedItem())) {
                JOptionPane.showMessageDialog(this, "RN6: Cadastre como 'Aguardando', escale 1 Piloto e depois mude para 'Agendado'.", "Regra de Negócio", JOptionPane.WARNING_MESSAGE);
                return;
            }

            ItemCombo aviao = (ItemCombo) cbAviao.getSelectedItem();
            try (Connection conn = Conexao.conectar()) {
                if (aviaoEmManutencao(conn, aviao.id)) {
                    JOptionPane.showMessageDialog(this, "RN7: Avião 'Em manutenção' não pode ser escalado!", "Regra de Negócio", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                String sql = "INSERT INTO VOO (id_voo, dh_partida, v_status, distancia_mm, local_origem, local_destino, id_aviao) VALUES (?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setInt(1, Integer.parseInt(txtId.getText().trim()));
                    stmt.setTimestamp(2, Timestamp.valueOf(txtPartida.getText().trim()));
                    stmt.setString(3, cbStatus.getSelectedItem().toString());
                    stmt.setFloat(4, Float.parseFloat(txtDistancia.getText().trim()));
                    stmt.setString(5, txtOrigem.getText().trim());
                    stmt.setString(6, txtDestino.getText().trim());
                    stmt.setInt(7, aviao.id);
                    stmt.executeUpdate();
                }

                JOptionPane.showMessageDialog(this, "Voo cadastrado!");
                btnListar.doClick();
                btnLimpar.doClick();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao cadastrar: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnAtualizar.addActionListener(e -> {
            if (txtId.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Selecione um voo na tabela!");
                return;
            }
            if (txtOrigem.getText().trim().equalsIgnoreCase(txtDestino.getText().trim())) {
                JOptionPane.showMessageDialog(this, "RN9: Origem e destino devem ser diferentes!", "Regra de Negócio", JOptionPane.WARNING_MESSAGE);
                return;
            }

            int idVoo = Integer.parseInt(txtId.getText().trim());
            ItemCombo aviao = (ItemCombo) cbAviao.getSelectedItem();

            try (Connection conn = Conexao.conectar()) {
                if (aviaoEmManutencao(conn, aviao.id)) {
                    JOptionPane.showMessageDialog(this, "RN7: Avião 'Em manutenção' não pode ser escalado!", "Regra de Negócio", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                if ("Agendado".equals(cbStatus.getSelectedItem())) {
                    String sqlPiloto = "SELECT COUNT(*) FROM PARTICIPA WHERE id_voo = ? AND LOWER(funcao) LIKE '%piloto%'";
                    try (PreparedStatement stPil = conn.prepareStatement(sqlPiloto)) {
                        stPil.setInt(1, idVoo);
                        ResultSet rsPil = stPil.executeQuery();
                        if (rsPil.next() && rsPil.getInt(1) == 0) {
                            JOptionPane.showMessageDialog(this, "RN6: Precisa de pelo menos 1 Piloto escalado!", "Regra de Negócio", JOptionPane.WARNING_MESSAGE);
                            return;
                        }
                    }
                }

                String sql = "UPDATE VOO SET dh_partida = ?, v_status = ?, distancia_mm = ?, local_origem = ?, local_destino = ?, id_aviao = ? WHERE id_voo = ?";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setTimestamp(1, Timestamp.valueOf(txtPartida.getText().trim()));
                    stmt.setString(2, cbStatus.getSelectedItem().toString());
                    stmt.setFloat(3, Float.parseFloat(txtDistancia.getText().trim()));
                    stmt.setString(4, txtOrigem.getText().trim());
                    stmt.setString(5, txtDestino.getText().trim());
                    stmt.setInt(6, aviao.id);
                    stmt.setInt(7, idVoo);

                    if (stmt.executeUpdate() > 0) {
                        JOptionPane.showMessageDialog(this, "Voo atualizado!");
                        btnListar.doClick();
                        btnLimpar.doClick();
                    }
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao atualizar: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnEscalar.addActionListener(e -> {
            if (txtId.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Selecione um voo primeiro!");
                return;
            }
            int idVoo = Integer.parseInt(txtId.getText().trim());
            ItemCombo trip = (ItemCombo) cbTripulante.getSelectedItem();
            String funcao = cbFuncao.getSelectedItem().toString();

            try (Connection conn = Conexao.conectar()) {
                String sqlLic = "SELECT t.vali_licenca, v.dh_partida FROM TRIPULANTES t, VOO v WHERE t.id_tripulante = ? AND v.id_voo = ?";
                try (PreparedStatement stLic = conn.prepareStatement(sqlLic)) {
                    stLic.setInt(1, trip.id);
                    stLic.setInt(2, idVoo);
                    ResultSet rsLic = stLic.executeQuery();
                    if (rsLic.next()) {
                        Date validade = rsLic.getDate("vali_licenca");
                        Date dataVoo = new Date(rsLic.getTimestamp("dh_partida").getTime());
                        if (validade.before(dataVoo)) {
                            JOptionPane.showMessageDialog(this, "RN5: Licença vencida!\nValidade: " + validade, "Regra de Negócio", JOptionPane.WARNING_MESSAGE);
                            return;
                        }
                    }
                }

                String sqlIns = "INSERT INTO PARTICIPA (id_tripulante, id_voo, funcao) VALUES (?, ?, ?)";
                try (PreparedStatement stIns = conn.prepareStatement(sqlIns)) {
                    stIns.setInt(1, trip.id);
                    stIns.setInt(2, idVoo);
                    stIns.setString(3, funcao);
                    stIns.executeUpdate();
                }

                JOptionPane.showMessageDialog(this, trip.texto + " escalado(a) como " + funcao + "!");
                btnListar.doClick();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao escalar tripulante: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnRemover.addActionListener(e -> {
            if (txtId.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Selecione um voo para remover!");
                return;
            }
            int opcao = JOptionPane.showConfirmDialog(this,
                "Remover este voo apagará tripulantes, embarques e bagagens vinculados.\nDeseja continuar?",
                "Confirmar Remoção", JOptionPane.YES_NO_OPTION);
            if (opcao != JOptionPane.YES_OPTION) {
                return;
            }

            int idVoo = Integer.parseInt(txtId.getText().trim());
            try (Connection conn = Conexao.conectar()) {
                conn.setAutoCommit(false); // Inicia transação
                try (PreparedStatement s1 = conn.prepareStatement("DELETE FROM BAGAGEM WHERE id_voo = ?");
                     PreparedStatement s2 = conn.prepareStatement("DELETE FROM EMBARCA WHERE id_voo = ?");
                     PreparedStatement s3 = conn.prepareStatement("DELETE FROM PARTICIPA WHERE id_voo = ?");
                     PreparedStatement s4 = conn.prepareStatement("DELETE FROM VOO WHERE id_voo = ?")) {

                    s1.setInt(1, idVoo);
                    s1.executeUpdate();
                    s2.setInt(1, idVoo);
                    s2.executeUpdate();
                    s3.setInt(1, idVoo);
                    s3.executeUpdate();
                    s4.setInt(1, idVoo);
                    s4.executeUpdate();

                    conn.commit();
                    JOptionPane.showMessageDialog(this, "Voo removido com sucesso!");
                    btnListar.doClick();
                    btnLimpar.doClick();
                } catch (Exception ex) {
                    conn.rollback();
                    throw ex;
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao remover voo: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        painel.add(topo, BorderLayout.NORTH);
        painel.add(new JScrollPane(tabela), BorderLayout.CENTER);
        return painel;
    }

    // ==================== ABA 5: EMBARQUE & BAGAGEM ====================
    
    // ==================== ABA 5: EMBARQUE ====================
    private JPanel criarPainelEmbarque() {
        JPanel painel = new JPanel(new BorderLayout(10, 10));
        painel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JComboBox<ItemCombo> cbVoo = new JComboBox<>();
        JComboBox<ItemCombo> cbFormiga = new JComboBox<>();
        JTextField txtAssento = new JTextField();

        carregarCombo(cbVoo, "SELECT id_voo, local_origem || ' -> ' || local_destino FROM VOO ORDER BY id_voo");
        carregarCombo(cbFormiga, "SELECT id_formiga, Fnome FROM FORMIGA ORDER BY id_formiga");

        JPanel form = new JPanel(new BorderLayout(5, 8));
        form.setBorder(new TitledBorder("Embarcar Passageiro"));

        JPanel campos = new JPanel(new GridLayout(3, 2, 8, 6));
        campos.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        campos.add(new JLabel("Voo:"));
        campos.add(cbVoo);
        campos.add(new JLabel("Formiga:"));
        campos.add(cbFormiga);
        campos.add(new JLabel("Nº Assento:"));
        campos.add(txtAssento);

        JButton btnEmbarcar = new JButton("Confirmar Embarque");
        JButton btnAtualizar = new JButton("Atualizar Assento");
        JButton btnCancelar = new JButton("Cancelar Embarque");
        JButton btnListar = new JButton("Listar");
        JButton btnLimpar = new JButton("Novo / Limpar");

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 2));
        botoes.add(btnEmbarcar);
        botoes.add(btnAtualizar);
        botoes.add(btnCancelar);
        botoes.add(btnListar);
        botoes.add(btnLimpar);

        form.add(campos, BorderLayout.CENTER);
        form.add(botoes, BorderLayout.SOUTH);

        DefaultTableModel modelo = criarModeloTabela(new String[]{
            "Voo", "Assento", "Passageiro", "Espécie", "Bagagem", "ID Formiga"
        });
        JTable tabela = new JTable(modelo);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        esconderColuna(tabela, 5);

        tabela.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tabela.getSelectedRow() != -1) {
                int r = tabela.getSelectedRow();
                selecionarItemCombo(cbVoo, Integer.parseInt(modelo.getValueAt(r, 0).toString()));
                txtAssento.setText(modelo.getValueAt(r, 1).toString());
                selecionarItemCombo(cbFormiga, Integer.parseInt(modelo.getValueAt(r, 5).toString()));
                cbVoo.setEnabled(false);
                cbFormiga.setEnabled(false);
            }
        });

        btnLimpar.addActionListener(e -> {
            tabela.clearSelection();
            cbVoo.setEnabled(true);
            cbFormiga.setEnabled(true);
            txtAssento.setText("");
        });

        btnListar.addActionListener(e -> {
            ItemCombo vooSel = (ItemCombo) cbVoo.getSelectedItem();
            ItemCombo formSel = (ItemCombo) cbFormiga.getSelectedItem();
            carregarCombo(cbVoo, "SELECT id_voo, local_origem || ' -> ' || local_destino FROM VOO ORDER BY id_voo");
            carregarCombo(cbFormiga, "SELECT id_formiga, Fnome FROM FORMIGA ORDER BY id_formiga");
            if (vooSel != null) selecionarItemCombo(cbVoo, vooSel.id);
            if (formSel != null) selecionarItemCombo(cbFormiga, formSel.id);

            modelo.setRowCount(0);
            String sql = "SELECT em.id_voo, em.assento, f.Fnome, esp.nome AS esp, "
                    + "COALESCE(b.descricao || ' (' || b.peso_g || 'g)', 'Sem bagagem') AS bag, "
                    + "em.id_formiga "
                    + "FROM EMBARCA em "
                    + "JOIN FORMIGA f ON em.id_formiga = f.id_formiga "
                    + "JOIN ESPECIE esp ON f.id_especie = esp.id_especie "
                    + "LEFT JOIN BAGAGEM b ON b.id_formiga = em.id_formiga AND b.id_voo = em.id_voo "
                    + "ORDER BY em.id_voo, em.assento";

            try (Connection conn = Conexao.conectar();
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) {
                    modelo.addRow(new Object[]{
                        rs.getInt("id_voo"),
                        rs.getInt("assento"),
                        rs.getString("Fnome"),
                        rs.getString("esp"),
                        rs.getString("bag"),
                        rs.getInt("id_formiga")
                    });
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao listar: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnEmbarcar.addActionListener(e -> {
            try {
                int assento = Integer.parseInt(txtAssento.getText().trim());
                ItemCombo voo = (ItemCombo) cbVoo.getSelectedItem();
                ItemCombo formiga = (ItemCombo) cbFormiga.getSelectedItem();

                try (Connection conn = Conexao.conectar()) {
                    if (!validarAssento(conn, voo.id, formiga.id, assento, false)) {
                        return;
                    }

                    // RN10: Conflito de horário
                    String sqlHora = "SELECT v2.id_voo FROM VOO v1 JOIN EMBARCA em ON em.id_formiga = ? "
                            + "JOIN VOO v2 ON em.id_voo = v2.id_voo WHERE v1.id_voo = ? AND v1.dh_partida = v2.dh_partida";
                    try (PreparedStatement stHora = conn.prepareStatement(sqlHora)) {
                        stHora.setInt(1, formiga.id);
                        stHora.setInt(2, voo.id);
                        ResultSet rsHora = stHora.executeQuery();
                        if (rsHora.next()) {
                            JOptionPane.showMessageDialog(this, "RN10: Conflito de horário com o voo " + rsHora.getInt("id_voo"), "Regra de Negócio", JOptionPane.WARNING_MESSAGE);
                            return;
                        }
                    }

                    // RN1: Rivalidade entre espécies a bordo
                    String sqlRival = "SELECT r.motivo, esp.nome AS rival "
                            + "FROM FORMIGA f1 "
                            + "JOIN RIVALIDADE r ON r.id_especie1 = f1.id_especie OR r.id_especie2 = f1.id_especie "
                            + "JOIN ESPECIE esp ON esp.id_especie = CASE WHEN r.id_especie1 = f1.id_especie THEN r.id_especie2 ELSE r.id_especie1 END "
                            + "WHERE f1.id_formiga = ? AND esp.id_especie IN ( "
                            + "    SELECT f2.id_especie FROM EMBARCA em JOIN FORMIGA f2 ON em.id_formiga = f2.id_formiga WHERE em.id_voo = ? "
                            + ")";
                    try (PreparedStatement stRiv = conn.prepareStatement(sqlRival)) {
                        stRiv.setInt(1, formiga.id);
                        stRiv.setInt(2, voo.id);
                        ResultSet rsRiv = stRiv.executeQuery();
                        if (rsRiv.next()) {
                            JOptionPane.showMessageDialog(this,
                                "RN1: RIVALIDADE BLOQUEADA!\nRival: " + rsRiv.getString("rival") + "\nMotivo: " + rsRiv.getString("motivo"),
                                "Regra de Negócio", JOptionPane.WARNING_MESSAGE);
                            return;
                        }
                    }

                    String sqlIns = "INSERT INTO EMBARCA (id_formiga, id_voo, assento) VALUES (?, ?, ?)";
                    try (PreparedStatement stIns = conn.prepareStatement(sqlIns)) {
                        stIns.setInt(1, formiga.id);
                        stIns.setInt(2, voo.id);
                        stIns.setInt(3, assento);
                        stIns.executeUpdate();
                    }

                    JOptionPane.showMessageDialog(this, "Embarque confirmado!");
                    btnListar.doClick();
                    btnLimpar.doClick();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao embarcar: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnAtualizar.addActionListener(e -> {
            try {
                int assento = Integer.parseInt(txtAssento.getText().trim());
                ItemCombo voo = (ItemCombo) cbVoo.getSelectedItem();
                ItemCombo formiga = (ItemCombo) cbFormiga.getSelectedItem();

                try (Connection conn = Conexao.conectar()) {
                    if (!validarAssento(conn, voo.id, formiga.id, assento, true)) {
                        return;
                    }
                    String sql = "UPDATE EMBARCA SET assento = ? WHERE id_formiga = ? AND id_voo = ?";
                    try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                        stmt.setInt(1, assento);
                        stmt.setInt(2, formiga.id);
                        stmt.setInt(3, voo.id);
                        if (stmt.executeUpdate() > 0) {
                            JOptionPane.showMessageDialog(this, "Assento atualizado!");
                            btnListar.doClick();
                            btnLimpar.doClick();
                        }
                    }
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao atualizar assento: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnCancelar.addActionListener(e -> {
            ItemCombo voo = (ItemCombo) cbVoo.getSelectedItem();
            ItemCombo formiga = (ItemCombo) cbFormiga.getSelectedItem();
            String sql = "DELETE FROM EMBARCA WHERE id_formiga = ? AND id_voo = ?";
            try (Connection conn = Conexao.conectar();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, formiga.id);
                stmt.setInt(2, voo.id);
                if (stmt.executeUpdate() > 0) {
                    JOptionPane.showMessageDialog(this, "Embarque cancelado!");
                    btnListar.doClick();
                    btnLimpar.doClick();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao cancelar embarque: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        painel.add(form, BorderLayout.NORTH);
        painel.add(new JScrollPane(tabela), BorderLayout.CENTER);
        return painel;
    }

    // ==================== ABA 6: BAGAGENS ====================
    private JPanel criarPainelBagagem() {
        JPanel painel = new JPanel(new BorderLayout(10, 10));
        painel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JComboBox<ItemCombo> cbVoo = new JComboBox<>();
        JComboBox<ItemCombo> cbFormiga = new JComboBox<>();
        JTextField txtIdBag = new JTextField();
        JTextField txtDescBag = new JTextField();
        JTextField txtPesoBag = new JTextField();

        carregarCombo(cbVoo, "SELECT id_voo, local_origem || ' -> ' || local_destino FROM VOO ORDER BY id_voo");
        carregarCombo(cbFormiga, "SELECT id_formiga, Fnome FROM FORMIGA ORDER BY id_formiga");

        JPanel form = new JPanel(new BorderLayout(5, 8));
        form.setBorder(new TitledBorder("Despachar Bagagem"));

        JPanel campos = new JPanel(new GridLayout(5, 2, 8, 6));
        campos.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        campos.add(new JLabel("ID Bagagem:"));
        campos.add(txtIdBag);
        campos.add(new JLabel("Voo:"));
        campos.add(cbVoo);
        campos.add(new JLabel("Formiga (Passageiro):"));
        campos.add(cbFormiga);
        campos.add(new JLabel("Descrição:"));
        campos.add(txtDescBag);
        campos.add(new JLabel("Peso (g):"));
        campos.add(txtPesoBag);

        JButton btnSalvar = new JButton("Registrar");
        JButton btnListar = new JButton("Listar");
        JButton btnAtualizar = new JButton("Atualizar");
        JButton btnRemover = new JButton("Remover");
        JButton btnLimpar = new JButton("Novo / Limpar");

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 2));
        botoes.add(btnSalvar);
        botoes.add(btnListar);
        botoes.add(btnAtualizar);
        botoes.add(btnRemover);
        botoes.add(btnLimpar);

        form.add(campos, BorderLayout.CENTER);
        form.add(botoes, BorderLayout.SOUTH);

        DefaultTableModel modelo = criarModeloTabela(new String[]{
            "ID Bagagem", "Voo", "Passageiro", "Descrição", "Peso (g)", "ID Formiga"
        });
        JTable tabela = new JTable(modelo);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        esconderColuna(tabela, 5);

        tabela.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tabela.getSelectedRow() != -1) {
                int r = tabela.getSelectedRow();
                txtIdBag.setText(modelo.getValueAt(r, 0).toString());
                selecionarItemCombo(cbVoo, Integer.parseInt(modelo.getValueAt(r, 1).toString()));
                txtDescBag.setText(modelo.getValueAt(r, 3).toString());
                txtPesoBag.setText(modelo.getValueAt(r, 4).toString());
                selecionarItemCombo(cbFormiga, Integer.parseInt(modelo.getValueAt(r, 5).toString()));
                travarCampoId(txtIdBag, true);
                cbVoo.setEnabled(false);
                cbFormiga.setEnabled(false);
            }
        });

        btnLimpar.addActionListener(e -> {
            tabela.clearSelection();
            txtDescBag.setText("");
            txtPesoBag.setText("");
            cbVoo.setEnabled(true);
            cbFormiga.setEnabled(true);
            travarCampoId(txtIdBag, false);

            try (Connection conn = Conexao.conectar();
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT COALESCE(MAX(id_bagagem), 500) + 1 FROM BAGAGEM")) {
                if (rs.next()) {
                    txtIdBag.setText(rs.getString(1));
                }
            } catch (Exception ex) {
                txtIdBag.setText("");
            }
        });

        btnListar.addActionListener(e -> {
            ItemCombo vooSel = (ItemCombo) cbVoo.getSelectedItem();
            ItemCombo formSel = (ItemCombo) cbFormiga.getSelectedItem();
            carregarCombo(cbVoo, "SELECT id_voo, local_origem || ' -> ' || local_destino FROM VOO ORDER BY id_voo");
            carregarCombo(cbFormiga, "SELECT id_formiga, Fnome FROM FORMIGA ORDER BY id_formiga");
            if (vooSel != null) selecionarItemCombo(cbVoo, vooSel.id);
            if (formSel != null) selecionarItemCombo(cbFormiga, formSel.id);

            modelo.setRowCount(0);
            String sql = "SELECT b.id_bagagem, b.id_voo, f.Fnome, b.descricao, b.peso_g, b.id_formiga "
                    + "FROM BAGAGEM b "
                    + "JOIN FORMIGA f ON b.id_formiga = f.id_formiga "
                    + "ORDER BY b.id_bagagem";

            try (Connection conn = Conexao.conectar();
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) {
                    modelo.addRow(new Object[]{
                        rs.getInt("id_bagagem"),
                        rs.getInt("id_voo"),
                        rs.getString("Fnome"),
                        rs.getString("descricao"),
                        rs.getFloat("peso_g"),
                        rs.getInt("id_formiga")
                    });
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao listar bagagens: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnSalvar.addActionListener(e -> {
            ItemCombo voo = (ItemCombo) cbVoo.getSelectedItem();
            ItemCombo formiga = (ItemCombo) cbFormiga.getSelectedItem();
            String sql = "INSERT INTO BAGAGEM (id_bagagem, descricao, peso_g, id_formiga, id_voo) VALUES (?, ?, ?, ?, ?)";
            try (Connection conn = Conexao.conectar();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, Integer.parseInt(txtIdBag.getText().trim()));
                stmt.setString(2, txtDescBag.getText());
                stmt.setFloat(3, Float.parseFloat(txtPesoBag.getText().trim()));
                stmt.setInt(4, formiga.id);
                stmt.setInt(5, voo.id);
                stmt.executeUpdate();

                JOptionPane.showMessageDialog(this, "Bagagem registrada!");
                btnListar.doClick();
                btnLimpar.doClick();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao registrar bagagem: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnAtualizar.addActionListener(e -> {
            String sql = "UPDATE BAGAGEM SET descricao = ?, peso_g = ? WHERE id_bagagem = ?";
            try (Connection conn = Conexao.conectar();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, txtDescBag.getText());
                stmt.setFloat(2, Float.parseFloat(txtPesoBag.getText().trim()));
                stmt.setInt(3, Integer.parseInt(txtIdBag.getText().trim()));
                if (stmt.executeUpdate() > 0) {
                    JOptionPane.showMessageDialog(this, "Bagagem atualizada!");
                    btnListar.doClick();
                    btnLimpar.doClick();
                } else {
                    JOptionPane.showMessageDialog(this, "ID não encontrado.");
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao atualizar bagagem: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnRemover.addActionListener(e -> {
            int opcao = JOptionPane.showConfirmDialog(this, "Remover esta bagagem?", "Confirmar", JOptionPane.YES_NO_OPTION);
            if (opcao != JOptionPane.YES_OPTION) {
                return;
            }
            String sql = "DELETE FROM BAGAGEM WHERE id_bagagem = ?";
            try (Connection conn = Conexao.conectar();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, Integer.parseInt(txtIdBag.getText().trim()));
                if (stmt.executeUpdate() > 0) {
                    JOptionPane.showMessageDialog(this, "Bagagem removida!");
                    btnListar.doClick();
                    btnLimpar.doClick();
                } else {
                    JOptionPane.showMessageDialog(this, "ID não encontrado.");
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao remover bagagem: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        painel.add(form, BorderLayout.NORTH);
        painel.add(new JScrollPane(tabela), BorderLayout.CENTER);
        return painel;
    }

    // ==================== ABA 6: RIVALIDADES ====================
    private JPanel criarPainelRivalidade() {
        JPanel painel = new JPanel(new BorderLayout(10, 10));
        painel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JComboBox<ItemCombo> cbEsp1 = new JComboBox<>();
        JComboBox<ItemCombo> cbEsp2 = new JComboBox<>();
        JTextField txtMotivo = new JTextField();

        String sqlEspecies = "SELECT id_especie, nome FROM ESPECIE WHERE categoria = 'Formiga' ORDER BY id_especie";
        carregarCombo(cbEsp1, sqlEspecies);
        carregarCombo(cbEsp2, sqlEspecies);

        JButton btnSalvar = new JButton("Cadastrar");
        JButton btnListar = new JButton("Listar");
        JButton btnAtualizar = new JButton("Atualizar Motivo");
        JButton btnRemover = new JButton("Remover");
        JButton btnLimpar = new JButton("Novo / Limpar");

        JPanel form = new JPanel(new BorderLayout(5, 8));
        form.setBorder(new TitledBorder("Gerenciar Rivalidades entre Formigas (RN2: par único)"));

        JPanel campos = new JPanel(new GridLayout(3, 2, 8, 6));
        campos.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        campos.add(new JLabel("Espécie 1:"));
        campos.add(cbEsp1);
        campos.add(new JLabel("Espécie 2:"));
        campos.add(cbEsp2);
        campos.add(new JLabel("Motivo:"));
        campos.add(txtMotivo);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 2));
        botoes.add(btnSalvar);
        botoes.add(btnListar);
        botoes.add(btnAtualizar);
        botoes.add(btnRemover);
        botoes.add(btnLimpar);

        form.add(campos, BorderLayout.CENTER);
        form.add(botoes, BorderLayout.SOUTH);

        DefaultTableModel modelo = criarModeloTabela(new String[]{"Espécie 1", "Espécie 2", "Motivo do Conflito", "ID 1", "ID 2"});
        JTable tabela = new JTable(modelo);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        esconderColuna(tabela, 3);
        esconderColuna(tabela, 4);

        tabela.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tabela.getSelectedRow() != -1) {
                int r = tabela.getSelectedRow();
                selecionarItemCombo(cbEsp1, Integer.parseInt(modelo.getValueAt(r, 3).toString()));
                selecionarItemCombo(cbEsp2, Integer.parseInt(modelo.getValueAt(r, 4).toString()));
                txtMotivo.setText(modelo.getValueAt(r, 2).toString());
                cbEsp1.setEnabled(false);
                cbEsp2.setEnabled(false);
            }
        });

        btnLimpar.addActionListener(e -> {
            tabela.clearSelection();
            cbEsp1.setEnabled(true);
            cbEsp2.setEnabled(true);
            txtMotivo.setText("");
        });

        btnListar.addActionListener(e -> {
            modelo.setRowCount(0);
            String sql = "SELECT e1.nome AS esp1, e2.nome AS esp2, r.motivo, r.id_especie1, r.id_especie2 "
                    + "FROM RIVALIDADE r "
                    + "JOIN ESPECIE e1 ON r.id_especie1 = e1.id_especie "
                    + "JOIN ESPECIE e2 ON r.id_especie2 = e2.id_especie";
            try (Connection conn = Conexao.conectar();
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) {
                    modelo.addRow(new Object[]{
                        rs.getString("esp1"),
                        rs.getString("esp2"),
                        rs.getString("motivo"),
                        rs.getInt("id_especie1"),
                        rs.getInt("id_especie2")
                    });
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao listar: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnSalvar.addActionListener(e -> {
            int id1 = ((ItemCombo) cbEsp1.getSelectedItem()).id;
            int id2 = ((ItemCombo) cbEsp2.getSelectedItem()).id;
            if (id1 == id2) {
                JOptionPane.showMessageDialog(this, "Selecione duas espécies diferentes!");
                return;
            }
            int menor = Math.min(id1, id2);
            int maior = Math.max(id1, id2);

            try (Connection conn = Conexao.conectar()) {
                String sqlCheck = "SELECT 1 FROM RIVALIDADE WHERE (id_especie1 = ? AND id_especie2 = ?) OR (id_especie1 = ? AND id_especie2 = ?)";
                try (PreparedStatement check = conn.prepareStatement(sqlCheck)) {
                    check.setInt(1, menor);
                    check.setInt(2, maior);
                    check.setInt(3, maior);
                    check.setInt(4, menor);
                    if (check.executeQuery().next()) {
                        JOptionPane.showMessageDialog(this, "RN2: Este par de espécies já está cadastrado!", "Regra de Negócio", JOptionPane.WARNING_MESSAGE);
                        return;
                    }
                }

                String sqlIns = "INSERT INTO RIVALIDADE (id_especie1, id_especie2, motivo) VALUES (?, ?, ?)";
                try (PreparedStatement stmt = conn.prepareStatement(sqlIns)) {
                    stmt.setInt(1, menor);
                    stmt.setInt(2, maior);
                    stmt.setString(3, txtMotivo.getText());
                    stmt.executeUpdate();
                }

                JOptionPane.showMessageDialog(this, "Rivalidade registrada!");
                btnListar.doClick();
                btnLimpar.doClick();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao cadastrar: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnAtualizar.addActionListener(e -> {
            int id1 = ((ItemCombo) cbEsp1.getSelectedItem()).id;
            int id2 = ((ItemCombo) cbEsp2.getSelectedItem()).id;
            String sql = "UPDATE RIVALIDADE SET motivo = ? WHERE (id_especie1 = ? AND id_especie2 = ?) OR (id_especie1 = ? AND id_especie2 = ?)";
            try (Connection conn = Conexao.conectar();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, txtMotivo.getText());
                stmt.setInt(2, id1);
                stmt.setInt(3, id2);
                stmt.setInt(4, id2);
                stmt.setInt(5, id1);
                if (stmt.executeUpdate() > 0) {
                    JOptionPane.showMessageDialog(this, "Motivo atualizado!");
                    btnListar.doClick();
                    btnLimpar.doClick();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao atualizar: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnRemover.addActionListener(e -> {
            int opcao = JOptionPane.showConfirmDialog(this, "Remover esta rivalidade?", "Confirmar", JOptionPane.YES_NO_OPTION);
            if (opcao != JOptionPane.YES_OPTION) {
                return;
            }
            int id1 = ((ItemCombo) cbEsp1.getSelectedItem()).id;
            int id2 = ((ItemCombo) cbEsp2.getSelectedItem()).id;
            String sql = "DELETE FROM RIVALIDADE WHERE (id_especie1 = ? AND id_especie2 = ?) OR (id_especie1 = ? AND id_especie2 = ?)";
            try (Connection conn = Conexao.conectar();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, id1);
                stmt.setInt(2, id2);
                stmt.setInt(3, id2);
                stmt.setInt(4, id1);
                if (stmt.executeUpdate() > 0) {
                    JOptionPane.showMessageDialog(this, "Rivalidade removida!");
                    btnListar.doClick();
                    btnLimpar.doClick();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erro ao remover: " + ex.getMessage(), "Erro SQL", JOptionPane.ERROR_MESSAGE);
            }
        });

        painel.add(form, BorderLayout.NORTH);
        painel.add(new JScrollPane(tabela), BorderLayout.CENTER);
        return painel;
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel("com.sun.java.swing.plaf.windows.WindowsClassicLookAndFeel");
        } catch (Exception e) {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {
            }
        }
        SwingUtilities.invokeLater(() -> new SistemaAeroFormigaXP().setVisible(true));
    }
}