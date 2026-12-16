import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { loadingInterceptor } from '../loading.interceptor';
import { LoadingService } from '../../services/loading.service';

describe('loadingInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;
  let loadingServiceMock: { show: jest.Mock; hide: jest.Mock };

  beforeEach(() => {
    loadingServiceMock = {
      show: jest.fn(),
      hide: jest.fn(),
    };

    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([loadingInterceptor])),
        provideHttpClientTesting(),
        { provide: LoadingService, useValue: loadingServiceMock },
      ],
    });

    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('deve chamar show no início da mutação e hide ao finalizar', () => {
    http.post('/api/teste', { ok: true }).subscribe();

    expect(loadingServiceMock.show).toHaveBeenCalledTimes(1);
    expect(loadingServiceMock.hide).not.toHaveBeenCalled();

    const req = httpMock.expectOne('/api/teste');
    req.flush({});

    expect(loadingServiceMock.hide).toHaveBeenCalledTimes(1);
  });

  it('deve chamar show e hide em requisições GET binárias (blob) de exportação', () => {
    http.get('/api/reports/pdf', { responseType: 'blob' }).subscribe();

    expect(loadingServiceMock.show).toHaveBeenCalledTimes(1);
    const req = httpMock.expectOne('/api/reports/pdf');
    req.flush(new Blob());

    expect(loadingServiceMock.hide).toHaveBeenCalledTimes(1);
  });

  it('deve ignorar loading global em requisições GET JSON para permitir skeletons locais', () => {
    http.get('/api/teste').subscribe();

    expect(loadingServiceMock.show).not.toHaveBeenCalled();
    const req = httpMock.expectOne('/api/teste');
    req.flush({});

    expect(loadingServiceMock.hide).not.toHaveBeenCalled();
  });

  it('deve chamar hide mesmo em caso de erro em mutação', () => {
    http.post('/api/erro', {}).subscribe({
      error: () => {},
    });

    const req = httpMock.expectOne('/api/erro');
    req.error(new ProgressEvent('error'));

    expect(loadingServiceMock.hide).toHaveBeenCalledTimes(1);
  });

  it('deve ignorar loading se houver cabecalho X-Skip-Loading', () => {
    http.post('/api/silencioso', {}, { headers: { 'X-Skip-Loading': 'true' } }).subscribe();

    expect(loadingServiceMock.show).not.toHaveBeenCalled();
    const req = httpMock.expectOne('/api/silencioso');
    req.flush({});
    expect(loadingServiceMock.hide).not.toHaveBeenCalled();
  });

  it('deve ignorar loading se a url contiver /ping', () => {
    http.post('/api/public/ping', {}).subscribe();

    expect(loadingServiceMock.show).not.toHaveBeenCalled();
    const req = httpMock.expectOne('/api/public/ping');
    req.flush({});
    expect(loadingServiceMock.hide).not.toHaveBeenCalled();
  });

  it('deve ignorar loading em salvamento automatico de rascunho (isDraft: true)', () => {
    http.post('/api/academic/activities/1/submissions', { isDraft: true }).subscribe();

    expect(loadingServiceMock.show).not.toHaveBeenCalled();
    const req = httpMock.expectOne('/api/academic/activities/1/submissions');
    req.flush({});
    expect(loadingServiceMock.hide).not.toHaveBeenCalled();
  });
});
