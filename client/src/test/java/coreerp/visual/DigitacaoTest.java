package coreerp.visual;

import org.junit.jupiter.api.Test;

import javax.swing.JTextField;
import javax.swing.text.BadLocationException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DigitacaoTest {

    private static void digitar(JTextField campo, String texto) throws BadLocationException {
        for (char c : texto.toCharArray()) {
            campo.getDocument().insertString(campo.getDocument().getLength(), String.valueOf(c), null);
        }
    }

    @Test
    void cpfGanhaPontosETracoEParaNoDecimoPrimeiroDigito() throws BadLocationException {
        JTextField cpf = Digitacao.cpf(new JTextField());

        digitar(cpf, "1234567890912345");

        assertEquals("123.456.789-09", cpf.getText());
        assertEquals("12345678909", Digitacao.digitos(cpf.getText()));
    }

    @Test
    void cpfRecusaLetras() throws BadLocationException {
        JTextField cpf = Digitacao.cpf(new JTextField());

        digitar(cpf, "12a3");

        assertEquals("123", cpf.getText());
    }

    @Test
    void apagarDepoisDoSeparadorApagaOAlgarismoAnterior() throws BadLocationException {
        JTextField cpf = Digitacao.cpf(new JTextField("1234"));
        assertEquals("123.4", cpf.getText());

        cpf.getDocument().remove(3, 1);
        assertEquals("124", cpf.getText());
    }

    @Test
    void cpfOuCnpjTrocaDeMascaraPelaQuantidadeDeAlgarismos() throws BadLocationException {
        JTextField documento = Digitacao.cpfOuCnpj(new JTextField());

        digitar(documento, "45612378955");
        assertEquals("456.123.789-55", documento.getText());

        documento.setText("");
        digitar(documento, "112223330001819");
        assertEquals("11.222.333/0001-81", documento.getText());

        documento.getDocument().remove(documento.getDocument().getLength() - 1, 1);
        documento.getDocument().remove(documento.getDocument().getLength() - 1, 1);
        documento.getDocument().remove(documento.getDocument().getLength() - 1, 1);
        assertEquals("112.223.330-00", documento.getText());

        assertNull(Digitacao.cpfOuCnpjFormatado("1122a"));
    }

    @Test
    void cepGanhaOTracoEUfSoAceitaDuasLetrasMaiusculas() throws BadLocationException {
        JTextField cep = Digitacao.cep(new JTextField());
        digitar(cep, "133340109");
        assertEquals("13334-010", cep.getText());

        JTextField uf = Digitacao.uf(new JTextField());
        digitar(uf, "s1pr");
        assertEquals("SP", uf.getText());
    }

    @Test
    void mascaraSoPoeOSeparadorQuandoVemAlgarismoDepois() {
        assertEquals("", Digitacao.mascara("", "##/##/####"));
        assertEquals("15", Digitacao.mascara("15", "##/##/####"));
        assertEquals("15/0", Digitacao.mascara("150", "##/##/####"));
        assertEquals("15/08/1998", Digitacao.mascara("15081998", "##/##/####"));
        assertNull(Digitacao.mascara("150819981", "##/##/####"));
        assertNull(Digitacao.mascara("15a", "##/##/####"));
    }

    @Test
    void telefoneFormataFixoECelularEParaEmOnzeDigitos() {
        assertEquals("(1", Digitacao.telefoneFormatado("1"));
        assertEquals("(19) 3887", Digitacao.telefoneFormatado("193887"));
        assertEquals("(19) 3887-0001", Digitacao.telefoneFormatado("1938870001"));
        assertEquals("(19) 98111-0003", Digitacao.telefoneFormatado("19981110003"));
        assertNull(Digitacao.telefoneFormatado("199811100031"));
        assertNull(Digitacao.telefoneFormatado("19 abc"));
    }

    @Test
    void cpfSoRecebeOnzeDigitosMesmoColando() throws BadLocationException {
        JTextField cpf = Digitacao.cpf(new JTextField());

        cpf.getDocument().insertString(0, "123.456.789-0912", null);
        assertEquals("", cpf.getText());
        cpf.getDocument().insertString(0, "123.456.789-09", null);
        assertEquals("123.456.789-09", cpf.getText());
        digitar(cpf, "7");
        assertEquals("123.456.789-09", cpf.getText());
    }

    @Test
    void celularParaNoDecimoPrimeiroDigitoEFixoNoDecimo() throws BadLocationException {
        JTextField celular = Digitacao.telefone(new JTextField());
        JTextField fixo = Digitacao.telefone(new JTextField());

        digitar(celular, "199811100031234");
        digitar(fixo, "19388700019999");

        assertEquals("(19) 98111-0003", celular.getText());
        assertEquals("(19) 3887-0001", fixo.getText());
    }

    @Test
    void telefoneRecusaDddComZeroENumeroQueNaoExiste() throws BadLocationException {
        JTextField comZero = Digitacao.telefone(new JTextField());
        JTextField naoExiste = Digitacao.telefone(new JTextField());

        digitar(comZero, "019");
        digitar(naoExiste, "1978");

        assertEquals("(19", comZero.getText());
        assertEquals("(19", naoExiste.getText());
        assertEquals("(19) 98111", Digitacao.telefoneFormatado("1998111"));
    }

    @Test
    void apagarNoTelefoneNuncaEBloqueado() throws BadLocationException {
        JTextField fixo = Digitacao.telefone(new JTextField("1938870001"));
        assertEquals("(19) 3887-0001", fixo.getText());

        fixo.getDocument().remove(5, 1);

        assertEquals("(19) 887-0001", fixo.getText());
    }

    @Test
    void valorAceitaUmaVirgulaComDuasCasasETrocaOPontoFinal() {
        assertEquals("240,50", Digitacao.valorDigitado("240,50"));
        assertEquals("1.234,50", Digitacao.valorDigitado("1.234,50"));
        assertEquals("12,", Digitacao.valorDigitado("12."));
        assertNull(Digitacao.valorDigitado("12,505"));
        assertNull(Digitacao.valorDigitado("1,2,3"));
        assertNull(Digitacao.valorDigitado("12a"));
        assertNull(Digitacao.valorDigitado("12345678901"));
        assertEquals("1234567890,99", Digitacao.valorDigitado("1234567890,99"));
    }

    @Test
    void limiteRecusaOQuePassaDoTamanho() throws BadLocationException {
        JTextField nome = Digitacao.limitar(new JTextField(), 5);

        digitar(nome, "Leonor");

        assertEquals("Leono", nome.getText());
    }

    @Test
    void loginViraMinusculaERecusaEspacoEAcento() throws BadLocationException {
        JTextField login = Digitacao.login(new JTextField());

        digitar(login, "Ma rí.Costa");

        assertEquals("mar.costa", login.getText());
    }

    @Test
    void numeroAceitaSoAlgarismosAteOLimite() throws BadLocationException {
        JTextField dependentes = Digitacao.numero(new JTextField(), 2);

        digitar(dependentes, "1-23");

        assertEquals("12", dependentes.getText());
    }

    @Test
    void variosTelefonesSeguemAsRegrasDeCadaTelefone() throws BadLocationException {
        JTextField telefones = Digitacao.telefones(new JTextField());

        digitar(telefones, "(19) 98111-00031, 19 3887-00012x, 0");

        assertEquals("(19) 98111-0003, 19 3887-0001, ", telefones.getText());
    }

    @Test
    void horaGanhaOsDoisPontosEParaNoQuartoAlgarismo() throws BadLocationException {
        JTextField hora = Digitacao.hora(new JTextField());
        digitar(hora, "14305");
        assertEquals("14:30", hora.getText());
    }
}
