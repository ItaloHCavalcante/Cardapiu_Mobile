import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;


//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
public class Main {
    public static void main(String[] args) {
        List<Produto> itensCarrinho = new ArrayList<>();
        List<Carrinho> carrinho = new ArrayList<>();


        List<Carrinho> carrinho = new ArrayList<>();


        adicionarProduto(itensCarrinho, "CAMISA", "M", 100.00);
        adicionarProduto(itensCarrinho, "CALÇA", "P", 10.00);
        adicionarProduto(itensCarrinho, "CAMISA", "M", 100.00);
        adicionarProduto(itensCarrinho, "CAMISA", "M", 100.00);
        adicionarProduto(itensCarrinho, "CAMISA", "M", 100.00);
        adicionarProduto(itensCarrinho, "CAMISA", "M", 100.00);



        System.out.println(possuiVariacaoDuplicada(itensCarrinho));;
    }

    // Adicionando itens ao carrinho
    public static void adicionarProduto(List<Produto> lista, String id, String tamanho, double precoUnitario ){
        Produto novoItem = new Produto (id, tamanho, precoUnitario);
        lista.add(novoItem);
    }

    // Verificando se há duplicidade na lista de itens
    public static boolean possuiVariacaoDuplicada(List<Produto> lista){
        Hashtable<String, String> table = new Hashtable<>();

        for( Produto p : lista){
            String uniqueKey = p.id() + "_" + p.tamanho();
            if(table.containsKey(uniqueKey)){
                return true;
            }
            //Guarda a key na tabela
            table.put(uniqueKey, p.tamanho());
        }
        return false;
    }

    public static void processarCarrinho (List<Produto> lista, List<Carrinho> lista2){
        Hashtable<String, String> table = new Hashtable<>();
        int quantidade = 0;

        for( Produto p : lista){
            String uniqueKey = p.id() + "_" + p.tamanho() + "_" + p.precoUnitario();
            if(table.containsKey(uniqueKey)){
                quantidade++;
                table.put(uniqueKey, p.id() + "_" + p.tamanho());
            }
        }
        
    }
}

