package BD;
import java.sql.*;
import javax.swing.JOptionPane;

/**
 *
 * @author Ana Clara
 */
public class ConexaoBD {
    
    public static Connection getCon(){
        try{
           Class.forName("com.mysql.cj.jdbc.Driver");  // MUDANÇA AQUI: cj.jdbc
           Connection con=DriverManager.getConnection(
               "jdbc:mysql://localhost:3306/banco_sangue?useTimezone=true&serverTimezone=UTC", 
               "root", 
               ""
           );
           return con;
        }catch(Exception e){
            JOptionPane.showMessageDialog(null, "Erro na conexão: " + e.getMessage());
            e.printStackTrace();  // Para debug no console
            return null;
        }
    }
    
}