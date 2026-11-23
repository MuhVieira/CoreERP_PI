package coreerp.fornecedor.service;

import coreerp.fornecedor.dao.FornecedorDAO;
import coreerp.fornecedor.model.Fornecedor;

import java.util.List;

public class FornecedorService {
    private final FornecedorDAO fornecedorDAO;

    public FornecedorService(FornecedorDAO fornecedorDAO) {
        this.fornecedorDAO = fornecedorDAO;
    }

    public void salvar(Fornecedor fornecedor) {
        validarFornecedorObrigatorio(fornecedor);
        validarDocumentoDuplicado(fornecedor);
        fornecedorDAO.salvar(fornecedor);
    }

    public void atualizar(Fornecedor fornecedor) {
        validarFornecedorObrigatorio(fornecedor);
        if(fornecedor.getIdFornecedor()<=0){
            throw new IllegalArgumentException("ID do fornecedor inválido para atualização.");
        }
        fornecedorDAO.atualizar(fornecedor);
    }

    public void deletar(int idFornecedor) {
        Fornecedor fornecedor = fornecedorDAO.buscarPorId(idFornecedor);
        if(fornecedor == null){
            throw new IllegalArgumentException("Fornecedor com ID " + idFornecedor + " não foi encontrado.");
        }
        fornecedorDAO.deletar(idFornecedor);
    }
    public Fornecedor buscarPorId(int idFornecedor) {
        return fornecedorDAO.buscarPorId(idFornecedor);
    }

    public Fornecedor buscarPorDocumento(String documento) {
        return fornecedorDAO.buscarPorDocumento(documento);
    }

    public List<Fornecedor> buscarTodos() {
        return fornecedorDAO.listarTodos();
    }

    private void validarFornecedorObrigatorio(Fornecedor fornecedor) {
        if (fornecedor == null) {
            throw new IllegalArgumentException("O fornecedor não pode ser nulo.");
        }
    }

    private void validarDocumentoDuplicado(Fornecedor fornecedor) {
        if (fornecedor.getCpfCnpj() != null && !fornecedor.getCpfCnpj().trim().isEmpty()) {
            Fornecedor fornecedorExistente = fornecedorDAO.buscarPorDocumento(fornecedor.getCpfCnpj());
            if (fornecedorExistente != null) {
                throw new IllegalStateException("Já existe um cliente cadastrado com este CPF/CNPJ.");
            }
        }
    }
}