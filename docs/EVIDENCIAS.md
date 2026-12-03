# Upload e revisão de evidências

- Multipart: até 10 MB por arquivo e 20 MB por requisição. As propriedades `SPRING_SERVLET_MULTIPART_MAX_FILE_SIZE` e `SPRING_SERVLET_MULTIPART_MAX_REQUEST_SIZE` podem sobrescrever os valores do YAML; conferir o ambiente implantado.
- Excesso de tamanho retorna HTTP 413 com `mensagem`. O Tomcat aceita descartar até 20 MB para devolver a resposta de erro ao cliente.
- Upload: `POST /api/v1/inspecoes/{id}/fotos`, multipart com `arquivo` e `snapshotItemId` quando a foto pertence a um item. O serviço verifica que o item pertence à inspeção.
- Obter os IDs em `GET /api/v1/inspecoes/{id}/snapshot`. O `id` do snapshot é diferente de `itemOriginalId`.
- Na sincronização das respostas, `respostas[].snapshotItemId` identifica explicitamente o snapshot e é validado contra a inspeção. O campo legado `itemModeloId` continua aceito quando `snapshotItemId` não é informado.
- Visualizar: `GET /api/v1/inspecoes/{id}/fotos/{fotoId}/arquivo`, com autenticação. A lista de fotos já informa `urlArquivo`.

Fotos antigas sem vínculo continuam sem vínculo: não há informação suficiente no servidor para atribuir um item automaticamente. Uma falha antiga por arquivo perdido no dispositivo também não pode ser recuperada pela mudança do limite.

Verificação sem banco de produção:

```sh
./mvnw -Dtest=FotoInspecaoServiceTest,FotoUploadLimitTest,SincronizacaoSnapshotTest test
```

Os testes verificam o vínculo e os bytes do arquivo, rejeição de item de outra inspeção, upload multipart real de 2 MB e resposta 413 para 11 MB.
