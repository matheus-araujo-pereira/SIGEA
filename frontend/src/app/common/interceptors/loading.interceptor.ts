import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { finalize } from 'rxjs';
import { LoadingService } from '../services/loading.service';

/**
 * Interceptor HTTP funcional para acionar e desativar automaticamente o overlay de carregamento global
 * em mutações (POST, PUT, PATCH, DELETE) e exportações binárias (blob).
 *
 * Requisições GET de leitura permitem que os componentes exibam skeletons proporcionais ao layout,
 * mantendo o overlay apenas quando necessário. Também ignora requisições com 'X-Skip-Loading',
 * health check ('/ping') e salvamento automático de rascunho (isDraft: true).
 *
 * @param req  Requisição HTTP enviada.
 * @param next Próximo manipulador na cadeia de interceptores HTTP.
 * @returns Observable do fluxo de eventos HTTP.
 */
export const loadingInterceptor: HttpInterceptorFn = (req, next) => {
  const isDraftSave = Boolean((req.body as { isDraft?: boolean } | null)?.isDraft);
  const isReadOnlyGet = req.method === 'GET' && req.responseType !== 'blob';
  if (req.headers.has('X-Skip-Loading') || req.url.includes('/ping') || isDraftSave || isReadOnlyGet) {
    return next(req);
  }

  const loadingService = inject(LoadingService);
  loadingService.show();

  return next(req).pipe(
    finalize(() => {
      loadingService.hide();
    })
  );
};
