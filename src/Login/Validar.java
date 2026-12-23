package Login;

import Conexion.conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;


public class Validar {
    public String usuario;

    public String validar_usuario(String usu, String contra) {
        String retorno = "";
        String sql = "SELECT rol FROM usuario WHERE id_usuario = ? AND contraseña = ?";
        conexion con = new conexion();
        try (Connection acceso = con.conexion();
             PreparedStatement ps = acceso.prepareStatement(sql)) {
            ps.setString(1, usu);
            ps.setString(2, contra);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    retorno = rs.getString("rol");
                }
            }
        } catch (Exception e) {
            System.out.println("ERROR EN LA CONSULTA: " + e.getMessage());
        }
        return retorno;
    }

}
