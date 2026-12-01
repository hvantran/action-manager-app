import fileDownload from 'js-file-download';

import {
  PagingResult,
  PropertyMetadata,
  RestClient,
  SelectionData,
  SnackbarMessage,
  StepMetadata,
} from './GenericConstants';

export const ROOT_BREADCRUMB = 'Actions';
export const JOB_CATEGORY_VALUES: Array<SelectionData> = [
  { label: 'IO', value: 'IO' },
  { label: 'CPU', value: 'CPU' },
];
export const JOB_OUTPUT_TARGET_VALUES: Array<SelectionData> = [
  { label: 'CONSOLE', value: 'CONSOLE' },
  { label: 'METRIC', value: 'METRIC' },
];
export const JOB_SCHEDULE_TIME_SELECTION: Array<SelectionData> = [
  { label: '0', value: 0 },
  { label: '1 minutes', value: 1 },
  { label: '2 minutes', value: 2 },
  { label: '5 minutes', value: 5 },
  { label: '10 minutes', value: 10 },
  { label: '30 minutes', value: 30 },
  { label: '1 hour', value: 1 * 60 },
  { label: '2 hours', value: 2 * 60 },
  { label: '3 hours', value: 3 * 60 },
  { label: '6 hours', value: 6 * 60 },
  { label: '12 hours', value: 12 * 60 },
  { label: '24 hours', value: 24 * 60 },
];
export const ACTION_STATUS_SELECTION: Array<SelectionData> = [
  { label: 'INITIAL', value: 'INITIAL' },
  { label: 'ACTIVE', value: 'ACTIVE' },
];
export const JOB_STATUS_SELECTION: Array<SelectionData> = [
  { label: 'INITIAL', value: 'INITIAL' },
  { label: 'PAUSED', value: 'PAUSED' },
  { label: 'ACTIVE', value: 'ACTIVE' },
];
export const CHIP_RANDOM_COLOR = [
  '#2C5F2D',
  '#CC313D',
  '#20948B',
  '#1995AD',
  '#2F3C7E',
  '#101820',
  '#990011',
  '#00246B',
];

// Use window._env_ for runtime configuration (Docker-compatible)
// Gateway routes directly to backend services, no need for service name in path
export const ACTION_MANAGER_API_URL: string = `${(window as any)._env_.REACT_APP_ACTION_MANAGER_BACKEND_URL}/v1/actions`;
export const JOB_MANAGER_API_URL: string = `${(window as any)._env_.REACT_APP_ACTION_MANAGER_BACKEND_URL}/v1/jobs`;
export const STATISTICS_API_URL: string = `${(window as any)._env_.REACT_APP_ACTION_MANAGER_BACKEND_URL}/v1/statistics`;
export const TEMPLATE_BACKEND_URL: string = `${(window as any)._env_.REACT_APP_TEMPLATE_MANAGER_BACKEND_URL}/templates`;
export const KAFKA_NOTIFIER_BASE_URL: string = (window as any)._env_.REACT_APP_KAFKA_NOTIFIER_URL || 'http://kafkanotifier.local:6089';
export const DEFAULT_SLACK_WEBHOOK: string = (window as any)._env_.REACT_APP_DEFAULT_SLACK_WEBHOOK || '';
export const DEFAULT_JOB_CONTENT: string = `let Collections = Java.type('java.util.Collections');
let Collectors = Java.type('java.util.stream.Collectors');
let StreamSupport = Java.type('java.util.stream.StreamSupport');
let List = Java.type('java.util.List');
let ArrayList = Java.type('java.util.ArrayList');
let Map = Java.type('java.util.Map');
let HashMap = Java.type('java.util.HashMap');
let HttpResponse = Java.type('java.net.http.HttpResponse');
let Configuration = Java.type('com.jayway.jsonpath.Configuration');
let DocumentContext = Java.type('com.jayway.jsonpath.DocumentContext');
let JsonPath = Java.type('com.jayway.jsonpath.JsonPath');
let String = Java.type('java.lang.String');
let Duration = Java.type('java.time.Duration');
let ChronoUnit = Java.type('java.time.temporal.ChronoUnit');
let JSONObject = Java.type('net.minidev.json.JSONObject');
let IntStream = Java.type('java.util.stream.IntStream');
let AtomicInteger = Java.type('java.util.concurrent.atomic.AtomicInteger');


let StringUtils = Java.type('org.apache.commons.lang3.StringUtils');

let HttpClient = Java.type('java.net.http.HttpClient');
let Pair = Java.type('com.hoatv.fwk.common.ultilities.Pair');
let Triplet = Java.type('com.hoatv.fwk.common.ultilities.Triplet');
let CheckedFunction = Java.type('com.hoatv.fwk.common.services.CheckedFunction');
let CheckSupplier = Java.type('com.hoatv.fwk.common.services.CheckedSupplier');
let CheckConsumer = Java.type('com.hoatv.fwk.common.services.CheckedConsumer');

let DateTimeUtils = Java.type('com.hoatv.fwk.common.ultilities.DateTimeUtils');
let ObjectUtils = Java.type('com.hoatv.fwk.common.ultilities.ObjectUtils');
let MDCUtils = Java.type('com.hoatv.fwk.common.ultilities.MDCUtils');
let StringCommonUtils = Java.type('com.hoatv.fwk.common.ultilities.StringCommonUtils');
let JobResult = Java.type('com.hoatv.action.manager.services.JobResult');
let JobResultFactory = Java.type('com.hoatv.action.manager.services.JobResultFactory');
let RequestParams = Java.type('com.hoatv.fwk.common.services.HttpClientService.RequestParams');
let HttpMethod = Java.type('com.hoatv.fwk.common.services.HttpClientService.HttpMethod');
let HttpClientService = Java.type('com.hoatv.fwk.common.services.HttpClientService');

const NEWRELIC_ENDPOINT = "https://api.newrelic.com/graphql";
const NEWRELIC_REQUEST_HEADERS = Map.of('Content-Type', 'application/json', 'API-Key', '<api key>');


const JIRA_ENDPOINT = 'https://<jira URL>/wiki/rest/api/content';
const JIRA_REQUEST_HEADERS = Map.of('Content-Type', 'application/json', "Authorization", "Basic <token>")


function preExecute() {
    return null;
}

function execute(preExecuteReturnValues) {
}


function postExecute(result, preExecuteReturnValues) {
    reutrn result;
}


function createJiraConfluenceWikiPage(pageTitle, pageContent) {
  let pageContentData = {
  }
  return sendHttpPOSTRequest(JIRA_ENDPOINT, JIRA_REQUEST_HEADERS, JSON.stringify(pageContentData))
}

function sendNewRelicQuery(targetURL, newRelicQuery) {
    let postDataAsJSONString = '{"query":"{ actor {account(id: 153518) {  nrql(timeout: 120, query: \\"' + newRelicQuery + '\\") { results  }} }}", "variables":""}'; 
    let postData = JSON.parse(postDataAsJSONString)
    return sendHttpPOSTRequest(NEWRELIC_ENDPOINT, NEWRELIC_REQUEST_HEADERS, JSON.stringify(postData));
}

function sendHttpGETRequest(targetURL, headers) {
    let httpClient = HttpClient.newBuilder().build();
    let requestParams = RequestParams.builder(targetURL, httpClient)
        .method(HttpMethod.GET)
        .requestTimeoutInMs(60000)
        .headers(headers)
        .build();

    let response = httpClientService.sendHTTPRequest().apply(requestParams);
    let responseString = HttpClientService.asString(response);
    return Configuration.defaultConfiguration().jsonProvider().parse(responseString);
}

function sendHttpPOSTRequest(targetURL, headers, queryData) {
    let httpClient = HttpClient.newBuilder().build();
    let requestParams = RequestParams.builder(targetURL, httpClient)
        .method(HttpMethod.POST)
        .requestTimeoutInMs(60000)
        .headers(headers)
        .data(queryData)
        .build();

    let response = httpClientService.sendHTTPRequest().apply(requestParams);
    let responseString = HttpClientService.asString(response);
    return Configuration.defaultConfiguration().jsonProvider().parse(responseString);
}
`;

export interface JobDefinition {
  name: string | undefined;
  category: 'NORMAL' | 'SYSTEM' | undefined;
  description: string | undefined;
  configurations: string | undefined;
  content: string | undefined;
  isAsync: boolean | undefined;
  isScheduled: boolean | undefined;
  outputTargets: Array<string> | undefined;
  scheduleInterval: number | undefined;
  cronExpression: string | undefined;
  timezone: string | undefined;
  status: string | undefined;
  createdAt?: number | undefined;
  templates: string;
}

export interface ActionDefinition {
  name: string | undefined;
  description: string | undefined;
  configurations: string | undefined;
  createdAt?: number | undefined;
  status: string | undefined;
  jobs: Array<JobDefinition> | undefined;
}

export interface ActionOverview {
  hash: string;
  name: string;
  numberOfJobs: number;
  numberOfSuccessJobs: number;
  numberOfFailureJobs: number;
  numberOfPendingJobs: number;
  numberOfScheduleJobs: number;
  createdAt: number;
  status: string;
  isFavorite: boolean;
}

export interface ActionDetails {
  actionName: string;
  actionStatus: string;
  actionConfigurations: string;
}

export interface TemplateOverview {
  uuid: string;
  templateName: string;
  dataTemplateJSON: string;
  templateText: string;
  createdAt: number;
  updatedAt: number;
}

export interface JobOverview {
  hash: string;
  actionHash: string;
  name: string;
  state: string;
  executionStatus: string;
  status: string;
  failureNotes?: string;
  startedAt: number;
  elapsedTime: number;
  updatedAt: number;
  isSchedule?: boolean;
  schedule?: boolean;
  hasActiveConsumer?: boolean;
}

export interface JobDetailMetadata {
  name?: string;
  category: 'NORMAL' | 'SYSTEM' | undefined;
  description?: string;
  configurations?: string;
  content?: string;
  isAsync?: boolean;
  isScheduled: boolean;
  outputTargets?: Array<string>;
  scheduleInterval?: number;
  cronExpression?: string;
  timezone?: string;
  createdAt?: number;
  status?: string;
  templates: string;
}

export interface JobExecutionHistory {
  hash: string;
  jobId: string;
  actionId?: string;
  state: string;
  executionStatus: string;
  output?: string;
  failureNotes?: string;
  startedAt: number;
  endedAt: number;
  elapsedTime?: string;
  elapsedTimeMs?: number;
  createdAt: number;
  updatedAt: number;
}

export interface NotificationAction {
  type: 'call';
  params: {
    provider: 'SLACK';
    webhookURL: string;
    message: string;
  };
}

export interface NotifierConfigurationRequest {
  notifier: string;
  topic: string;
  rules: object;
  actions: NotificationAction[];
  enabled: boolean;
  description?: string;
  throttlePeriodMinutes?: number;
  throttlePermitsPerPeriod?: number;
}

export interface NotifierConfigurationResponse {
  id: string;
  notifier: string;
  topic: string;
  rules: object;
  actions: NotificationAction[];
  enabled: boolean;
  description?: string;
  createdAt: string;
  updatedAt?: string;
}

export const isAllDependOnPropsValid = (
  dependOnArr: Array<any>,
  properties: Array<PropertyMetadata> | undefined
): boolean => {
  for (let index = 0; index < dependOnArr.length; index += 2) {
    const dependOnPropName = dependOnArr[index];
    const dependOnPropValue = dependOnArr[index + 1];
    const dependOnProp = findPropertyByCondition(
      properties,
      (p) => p.propName === dependOnPropName && p.propValue === dependOnPropValue
    );
    if (dependOnProp === undefined) {
      return false;
    }
  }
  return true;
};

export const findPropertyByCondition = (
  properties: Array<PropertyMetadata> | undefined,
  filter: (property: PropertyMetadata) => boolean
): PropertyMetadata | undefined => {
  return properties ? properties.find(filter) : undefined;
};

export const getActionDefinition = (properties: Array<PropertyMetadata>): ActionDefinition => {
  const actionDescription = findPropertyByCondition(
    properties,
    (property) => property.propName === 'actionDescription'
  );
  const actionConfigurations = findPropertyByCondition(
    properties,
    (property) => property.propName === 'actionConfigurations'
  );
  const actionStatus = findPropertyByCondition(
    properties,
    (property) => property.propName === 'actionStatus'
  );
  const name = findPropertyByCondition(
    properties,
    (property) => property.propName === 'actionName'
  );
  const actionDefinition: ActionDefinition = {
    name: name?.propValue,
    description: actionDescription?.propValue,
    configurations: actionConfigurations?.propValue,
    jobs: undefined,
    status: actionStatus?.propValue,
  };
  return actionDefinition;
};

export const getJobDefinition = (properties: Array<PropertyMetadata>) => {
  const name = findPropertyByCondition(properties, (property) =>
    property.propName.startsWith('name')
  )?.propValue;
  const description = findPropertyByCondition(properties, (property) =>
    property.propName.startsWith('description')
  )?.propValue;
  const configurations = findPropertyByCondition(properties, (property) =>
    property.propName.startsWith('configurations')
  )?.propValue;
  const content = findPropertyByCondition(properties, (property) =>
    property.propName.startsWith('content')
  )?.propValue;
  const isAsync = findPropertyByCondition(properties, (property) =>
    property.propName.startsWith('isAsync')
  )?.propValue;
  const category = findPropertyByCondition(properties, (property) =>
    property.propName.startsWith('category')
  )?.propValue;
  const outputTargets = findPropertyByCondition(properties, (property) =>
    property.propName.startsWith('outputTargets')
  )?.propValue;
  const isScheduled = findPropertyByCondition(properties, (property) =>
    property.propName.startsWith('isScheduled')
  )?.propValue;
  const scheduleInterval = findPropertyByCondition(properties, (property) =>
    property.propName.startsWith('scheduleInterval')
  )?.propValue;
  const scheduleMode = findPropertyByCondition(properties, (property) =>
    property.propName.startsWith('scheduleMode')
  )?.propValue;
  const cronExpression = findPropertyByCondition(properties, (property) =>
    property.propName.startsWith('cronExpression')
  )?.propValue;
  const timezone = findPropertyByCondition(properties, (property) =>
    property.propName.startsWith('timezone')
  )?.propValue;
  const status = findPropertyByCondition(properties, (property) =>
    property.propName.startsWith('status')
  )?.propValue;
  const templateArrays = findPropertyByCondition(properties, (property) =>
    property.propName.startsWith('templates')
  )?.propValue;
  const templates = JSON.stringify(templateArrays);
  return {
    name,
    category,
    description,
    configurations,
    content,
    outputTargets,
    isAsync,
    status,
    isScheduled,
    templates,
    scheduleInterval: isScheduled && scheduleMode !== 'CRON' ? scheduleInterval : 0,
    cronExpression: isScheduled && scheduleMode === 'CRON' ? cronExpression : undefined,
    timezone: isScheduled && scheduleMode === 'CRON' ? timezone || 'UTC' : undefined,
  } as JobDefinition;
};

export const getJobDetails = (currentStepMetadata: Array<StepMetadata>) => {
  const findRelatedJobs = (currentStepMetadata: Array<StepMetadata>): Array<JobDefinition> => {
    return currentStepMetadata.map((stepMetadata) => getJobDefinition(stepMetadata.properties));
  };

  return findRelatedJobs(currentStepMetadata);
};

export class ActionAPI {
  static setFavoriteAction = async (
    actionId: string,
    isFavorite: boolean,
    restClient: RestClient,
    successCallback: () => void
  ) => {
    const requestOptions = {
      method: 'PATCH',
      headers: {
        Accept: 'application/json',
      },
    };

    const targetURL = `${ACTION_MANAGER_API_URL}/${actionId}/favorite?isFavorite=${isFavorite}`;
    await restClient.sendRequest(requestOptions, targetURL, () => {
      successCallback();
      return undefined;
    });
  };
  static loadTrashSummarysAsync = async (
    pageIndex: number,
    pageSize: number,
    orderBy: string,
    restClient: RestClient,
    successCallback: (pageingResult: PagingResult) => void
  ) => {
    const requestOptions = {
      method: 'GET',
      headers: {
        Accept: 'application/json',
      },
    };

    const targetURL = `${ACTION_MANAGER_API_URL}/trash?pageIndex=${pageIndex}&pageSize=${pageSize}&orderBy=${orderBy}`;
    await restClient.sendRequest(requestOptions, targetURL, async (response) => {
      const actionPagingResult = (await response.json()) as PagingResult;
      successCallback(actionPagingResult);
      return undefined;
    });
  };

  static loadActionSummarysAsync = async (
    pageIndex: number,
    pageSize: number,
    orderBy: string,
    restClient: RestClient,
    successCallback: (pageingResult: PagingResult) => void,
    status?: string
  ) => {
    const requestOptions = {
      method: 'GET',
      headers: {
        Accept: 'application/json',
      },
    };

    let targetURL = `${ACTION_MANAGER_API_URL}?pageIndex=${pageIndex}&pageSize=${pageSize}&orderBy=${orderBy}`;
    if (status) {
      targetURL += `&status=${status}`;
    }

    await restClient.sendRequest(requestOptions, targetURL, async (response) => {
      const actionPagingResult = (await response.json()) as PagingResult;
      successCallback(actionPagingResult);
      return undefined;
    });
  };

  static loadActionDetailAsync = async (
    actionId: string,
    restClient: RestClient,
    successCallback: (response: ActionDetails) => void
  ) => {
    const requestOptions = {
      method: 'GET',
      headers: {
        Accept: 'application/json',
      },
    };

    const targetURL = `${ACTION_MANAGER_API_URL}/${encodeURIComponent(actionId)}`;
    await restClient.sendRequest(requestOptions, targetURL, async (response) => {
      const actionDetailResult = await response.json();

      const actionDetail: ActionDetails = {
        actionName: actionDetailResult.name,
        actionStatus: actionDetailResult.status,
        actionConfigurations: actionDetailResult.configurations,
      };
      successCallback(actionDetail);
      return undefined;
    });
  };

  static loadRelatedJobsAsync = async (
    pageIndex: number,
    pageSize: number,
    orderBy: string,
    targetAction: string,
    restClient: RestClient,
    successCallback: (data: PagingResult) => void,
    searchText?: string
  ) => {
    const requestOptions = {
      method: 'GET',
      headers: {
        Accept: 'application/json',
      },
    };

    let targetURL = `${ACTION_MANAGER_API_URL}/${encodeURIComponent(targetAction)}/jobs?pageIndex=${encodeURIComponent(pageIndex)}&pageSize=${encodeURIComponent(pageSize)}&orderBy=${orderBy}`;
    if (searchText && searchText.trim() !== '') {
      targetURL += `&searchText=${encodeURIComponent(searchText.trim())}`;
    }
    await restClient.sendRequest(requestOptions, targetURL, async (response) => {
      const responseJSON = (await response.json()) as PagingResult;
      successCallback(responseJSON);
      return undefined;
    });
  };

  static deleteAction = async (
    actionId: string,
    restClient: RestClient,
    successCallback: () => void
  ) => {
    const requestOptions = {
      method: 'DELETE',
      headers: {
        Accept: 'application/json',
      },
    };
    const targetURL = `${ACTION_MANAGER_API_URL}/${actionId}`;
    await restClient.sendRequest(requestOptions, targetURL, () => {
      successCallback();
      return undefined;
    });
  };

  static softDeleteAction = async (
    actionId: string,
    restClient: RestClient,
    successCallback: () => void
  ) => {
    const requestOptions = {
      method: 'DELETE',
      headers: {
        Accept: 'application/json',
      },
    };
    const targetURL = `${ACTION_MANAGER_API_URL}/${actionId}?permanent=false`;
    await restClient.sendRequest(requestOptions, targetURL, () => {
      successCallback();
      return undefined;
    });
  };

  static permanentDeleteAction = async (
    actionId: string,
    restClient: RestClient,
    successCallback: () => void
  ) => {
    const requestOptions = {
      method: 'DELETE',
      headers: {
        Accept: 'application/json',
      },
    };
    const targetURL = `${ACTION_MANAGER_API_URL}/${actionId}?permanent=true`;
    await restClient.sendRequest(requestOptions, targetURL, () => {
      successCallback();
      return undefined;
    });
  };

  static restoreAction = async (
    actionId: string,
    restClient: RestClient,
    successCallback: () => void,
    targetStatus?: string
  ) => {
    const requestOptions = {
      method: 'PUT',
      headers: {
        Accept: 'application/json',
        'Content-Type': 'application/json',
      },
      body: targetStatus ? JSON.stringify({ targetStatus }) : undefined,
    };
    const targetURL = `${ACTION_MANAGER_API_URL}/${actionId}/restore`;
    await restClient.sendRequest(requestOptions, targetURL, () => {
      successCallback();
      return undefined;
    });
  };

  static createAction = async (
    restClient: RestClient,
    propertyMetadata: Array<PropertyMetadata>,
    successCallback: () => void
  ) => {
    const actionDefinition = getActionDefinition(propertyMetadata);
    const requestOptions = {
      method: 'POST',
      headers: {
        Accept: 'application/json',
        'Content-Type': 'application/json',
      },
      body: JSON.stringify(actionDefinition),
    };
    const targetURL = `${ACTION_MANAGER_API_URL}`;
    await restClient.sendRequest(requestOptions, targetURL, async () => {
      successCallback();
      return {
        message: 'Action created successfully',
        key: new Date().getTime(),
      } as SnackbarMessage;
    });
  };

  static updateAction = async (
    actionId: string,
    restClient: RestClient,
    propertyMetadata: Array<PropertyMetadata>,
    successCallback: () => void
  ) => {
    const actionDefinition = getActionDefinition(propertyMetadata);
    const requestOptions = {
      method: 'PUT',
      headers: {
        Accept: 'application/json',
        'Content-type': 'application/json',
      },
      body: JSON.stringify(actionDefinition),
    };
    const targetURL = `${ACTION_MANAGER_API_URL}/${actionId}`;
    await restClient.sendRequest(requestOptions, targetURL, async (response) => {
      successCallback();
      return {
        message: 'Action info has been updated successfully',
        key: new Date().getTime(),
      } as SnackbarMessage;
    });
  };

  static async importFromFile(
    uploadFormData: FormData,
    restClient: RestClient,
    successCallback: (actionName: string) => void
  ) {
    const requestOptions = {
      method: 'POST',
      body: uploadFormData,
    };
    const targetURL = `${ACTION_MANAGER_API_URL}/import`;
    await restClient.sendRequest(requestOptions, targetURL, async (response) => {
      const responseJSON = await response.json();
      successCallback(responseJSON.name);
      return undefined;
    });
  }

  static export = async (actionId: string, actionName: string, restClient: RestClient) => {
    const requestOptions = {
      method: 'GET',
      headers: {},
    };
    const targetURL = `${ACTION_MANAGER_API_URL}/${actionId}/export`;
    await restClient.sendRequest(requestOptions, targetURL, async (response) => {
      const blob = await response.blob();
      const fileName = response.headers.get('X-DOWNLOAD-FILE-NAME');
      fileDownload(blob, fileName || `${actionName}.zip`);
      return {
        message: 'The action is export sucessfully',
        key: new Date().getTime(),
      } as SnackbarMessage;
    });
  };

  static archive = async (
    actionId: string,
    restClient: RestClient,
    successCallback: () => void
  ) => {
    const requestOptions = {
      method: 'PUT',
      headers: {
        Accept: 'application/json',
      },
    };
    const targetURL = `${ACTION_MANAGER_API_URL}/${actionId}/archive`;
    await restClient.sendRequest(requestOptions, targetURL, () => {
      successCallback();
      return undefined;
    });
  };

  static restore = async (
    actionId: string,
    restClient: RestClient,
    successCallback: () => void
  ) => {
    const requestOptions = {
      method: 'PUT',
      headers: {
        Accept: 'application/json',
      },
    };
    const targetURL = `${ACTION_MANAGER_API_URL}/${actionId}/restore`;
    await restClient.sendRequest(requestOptions, targetURL, () => {
      successCallback();
      return undefined;
    });
  };

  static pauseAction = async (
    actionId: string,
    restClient: RestClient,
    successCallback: () => void
  ) => {
    const requestOptions = {
      method: 'PUT',
      headers: {
        Accept: 'application/json',
      },
    };
    const targetURL = `${ACTION_MANAGER_API_URL}/${actionId}/pause`;
    await restClient.sendRequest(requestOptions, targetURL, async () => {
      successCallback();
      return {
        message: 'Action has been paused successfully',
        key: new Date().getTime(),
      } as SnackbarMessage;
    });
  };

  static replayAction = async (
    actionId: string,
    restClient: RestClient,
    successCallback: () => void
  ) => {
    const requestOptions = {
      method: 'POST',
      headers: {
        Accept: 'application/json',
      },
    };
    const targetURL = `${ACTION_MANAGER_API_URL}/${actionId}/replays`;
    await restClient.sendRequest(requestOptions, targetURL, async () => {
      successCallback();
      return undefined;
    });
  };

  static replayFailures = async (
    actionId: string,
    restClient: RestClient,
    successCallback: () => void
  ) => {
    const requestOptions = {
      method: 'POST',
      headers: {
        Accept: 'application/json',
      },
    };
    const targetURL = `${ACTION_MANAGER_API_URL}/${actionId}/failure-replays`;
    await restClient.sendRequest(requestOptions, targetURL, async () => {
      successCallback();
      return undefined;
    });
  };

  static replayJob = async (actionId: string, jobId: string, restClient: RestClient) => {
    const requestOptions = {
      method: 'POST',
      headers: {
        Accept: 'application/json',
      },
    };
    const targetURL = `${ACTION_MANAGER_API_URL}/${actionId}/jobs/${jobId}/replays`;
    await restClient.sendRequest(requestOptions, targetURL, async () => {
      return undefined;
    });
  };

  /**
   * Search actions by name or description
   * @param searchText the text to search for in action name or description
   * @param pageIndex page index (0-based)
   * @param pageSize number of results per page
   * @param restClient REST client instance
   * @param successCallback callback function with search results
   */
  static searchActions = async (
    searchText: string,
    pageIndex: number,
    pageSize: number,
    restClient: RestClient,
    successCallback: (pagingResult: PagingResult) => void
  ) => {
    const requestOptions = {
      method: 'GET',
      headers: {
        Accept: 'application/json',
      },
    };

    const targetURL = `${ACTION_MANAGER_API_URL}/search?search=${encodeURIComponent(searchText)}&pageIndex=${pageIndex}&pageSize=${pageSize}`;
    
    await restClient.sendRequest(requestOptions, targetURL, async (response) => {
      const searchResult = (await response.json()) as PagingResult;
      successCallback(searchResult);
      return undefined;
    });
  };
}

export class TemplateAPI {
  static async search(
    name: string,
    restClient: RestClient,
    successCallback: (templateOverviews: Array<TemplateOverview>) => void
  ) {
    const requestOptions = {
      method: 'GET',
      headers: {},
    };
    const targetURL = `${TEMPLATE_BACKEND_URL}/search?name=${name}`;
    await restClient.sendRequest(requestOptions, targetURL, async (response) => {
      const templateOverviews = (await response.json()) as Array<TemplateOverview>;
      successCallback(templateOverviews);
      return undefined;
    });
  }
}

export interface DryRunResult {
  jobName?: string;
  status: 'SUCCESS' | 'FAILURE';
  result?: unknown;
  elapsedTimeMs: number;
  errorMessage?: string;
  stackTrace?: string;
}

export class JobAPI {
  static async previewCron(expression: string, timezone: string, restClient: RestClient) {
    const targetURL = `${JOB_MANAGER_API_URL}/cron-preview?expression=${encodeURIComponent(expression)}&timezone=${encodeURIComponent(timezone || 'UTC')}`;
    const response = await fetch(targetURL, {
      method: 'GET',
      headers: { Accept: 'application/json' },
      credentials: 'include',
    });
    if (!response.ok) {
      let message = 'Invalid cron expression or timezone';
      try {
        const error = await response.json();
        message = error.message || message;
      } catch {
        // Keep the standard validation message when the server has no JSON detail.
      }
      throw new Error(message);
    }
    return await response.json() as { timezone: string; nextExecutions: Array<string> };
  }
  static create = async (
    actionId: string,
    restClient: RestClient,
    propertyMetadata: Array<PropertyMetadata>,
    successCallback: () => void
  ) => {
    const jobDefinition = getJobDefinition(propertyMetadata);
    await JobAPI.new(actionId, [jobDefinition], restClient, successCallback);
  };

  static update = async (
    jobId: string,
    restClient: RestClient,
    propertyMetadata: Array<PropertyMetadata>,
    successCallback: () => void
  ) => {
    const jobDefinition = getJobDefinition(propertyMetadata);
    const requestOptions = {
      method: 'PUT',
      headers: {
        Accept: 'application/json',
        'Content-type': 'application/json',
      },
      body: JSON.stringify(jobDefinition),
    };

    const targetURL = `${JOB_MANAGER_API_URL}/${jobId}`;
    await restClient.sendRequest(requestOptions, targetURL, async (response) => {
      successCallback();
      return {
        message: 'Job info has been updated successfully',
        key: new Date().getTime(),
      } as SnackbarMessage;
    });
  };

  static async pause(jobId: string, jobName: string, restClient: RestClient) {
    const requestOptions = {
      method: 'PUT',
      headers: {},
    };
    const targetURL = `${JOB_MANAGER_API_URL}/${jobId}/pause`;
    await restClient.sendRequest(requestOptions, targetURL, async () => {
      return {
        message: `Job ${jobName} has been paused`,
        key: new Date().getTime(),
      } as SnackbarMessage;
    });
  }

  static async new(
    actionId: string,
    jobDefinitions: Array<JobDefinition>,
    restClient: RestClient,
    successCallback: () => void
  ) {
    const requestOptions = {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(jobDefinitions),
    };

    const targetURL = `${ACTION_MANAGER_API_URL}/${actionId}/jobs`;
    await restClient.sendRequest(requestOptions, targetURL, async (response) => {
      successCallback();
      return undefined;
    });
  }

  static async delete(
    jobId: string,
    jobName: string,
    restClient: RestClient,
    successCallback: () => void
  ) {
    const requestOptions = {
      method: 'DELETE',
      headers: {},
    };
    const targetURL = `${JOB_MANAGER_API_URL}/${jobId}`;
    await restClient.sendRequest(requestOptions, targetURL, async () => {
      successCallback();
      return {
        message: `Job ${jobName} has been deleted`,
        key: new Date().getTime(),
      } as SnackbarMessage;
    });
  }

  static async resume(actionId: string, jobId: string, jobName: string, restClient: RestClient) {
    const requestOptions = {
      method: 'PUT',
      headers: {},
    };
    const targetURL = `${ACTION_MANAGER_API_URL}/${actionId}/jobs/${jobId}/resume`;
    await restClient.sendRequest(requestOptions, targetURL, async () => {
      return {
        message: `Job ${jobName} has been resumed`,
        key: new Date().getTime(),
      } as SnackbarMessage;
    });
  }

  static async load(jobId: string, restClient: RestClient, successCallback: (data: any) => void) {
    const requestOptions = {
      method: 'GET',
      headers: {
        Accept: 'application/json',
      },
    };

    const targetURL = `${JOB_MANAGER_API_URL}/${jobId}`;
    await restClient.sendRequest(requestOptions, targetURL, async (response) => {
      const jobDetail: JobDetailMetadata = (await response.json()) as JobDetailMetadata;
      successCallback(jobDetail);
      return undefined;
    });
  }

  static loadRelatedJobsAsync = async (
    pageIndex: number,
    pageSize: number,
    orderBy: string,
    restClient: RestClient,
    successCallback: (data: any) => void,
    status?: string | null
  ) => {
    const requestOptions = {
      method: 'GET',
      headers: {
        Accept: 'application/json',
      },
    };

    let targetURL = `${JOB_MANAGER_API_URL}?pageIndex=${encodeURIComponent(pageIndex)}&pageSize=${encodeURIComponent(pageSize)}&orderBy=${orderBy}`;
    if (status) {
      targetURL += `&status=${encodeURIComponent(status)}`;
    }
    await restClient.sendRequest(requestOptions, targetURL, async (response) => {
      const responseJSON = (await response.json()) as PagingResult;
      successCallback(responseJSON);
      return undefined;
    });
  };

  static async dryRun(
    restClient: RestClient,
    propertyMetadata: Array<PropertyMetadata>,
    actionId: string,
    onResult?: (result: DryRunResult) => void,
    onError?: (errorMessage: string) => void
  ) {
    const jobDefinition = getJobDefinition(propertyMetadata);
    const requestOptions = {
      method: 'POST',
      headers: {
        'Content-type': 'application/json',
        Accept: 'application/json',
      },
      body: JSON.stringify(jobDefinition),
    };

    const targetURL = `${JOB_MANAGER_API_URL}/validations?actionId=${encodeURIComponent(actionId)}`;
    await restClient.sendRequest(
      requestOptions,
      targetURL,
      async (response) => {
        const dryRunResult = (await response.json()) as DryRunResult;
        onResult?.(dryRunResult);
        return undefined;
      },
      async (response) => {
        let message = `Dry run request failed (${response.status})`;
        try {
          const errorJson = await response.json();
          if (errorJson?.message) {
            message = errorJson.message;
          }
        } catch {
          // ignore non-JSON error body
        }
        onError?.(message);
        return {
          message,
          key: new Date().getTime(),
        } as SnackbarMessage;
      }
    );
  }

  static loadExecutionsAsync = async (
    jobId: string,
    pageIndex: number,
    pageSize: number,
    restClient: RestClient,
    successCallback: (data: PagingResult) => void
  ) => {
    const requestOptions = {
      method: 'GET',
      headers: {
        Accept: 'application/json',
      },
    };

    const targetURL = `${JOB_MANAGER_API_URL}/${encodeURIComponent(jobId)}/executions?pageIndex=${encodeURIComponent(pageIndex)}&pageSize=${encodeURIComponent(pageSize)}`;
    await restClient.sendRequest(requestOptions, targetURL, async (response) => {
      const responseJSON = (await response.json()) as PagingResult;
      successCallback(responseJSON);
      return undefined;
    });
  };
}

export class KafkaNotifierAPI {
  /**
   * Format job name to topic name
   * Must match backend logic in KafkaConsumerStatusService.java:
   * String jobNameFormalize = topicName.toLowerCase().replace(" ", "-");
   * String topic = JOB_MANAGER_METRIC_NAME_PREFIX + "-for-" + jobNameFormalize;
   * 
   * @param jobName - The job name to format
   * @returns Formatted topic name: "job-manager-for-{normalized-job-name}"
   * @example formatTopicName("My Job Name") => "job-manager-for-my-job-name"
   */
  static formatTopicName(jobName: string): string {
    const normalized = jobName.toLowerCase().replace(/\s+/g, '-');
    return `job-manager-for-${normalized}`;
  }

  /**
   * Create a new notifier configuration in Spring Kafka Notifier
   * 
   * @param request - The notifier configuration request
   * @param restClient - RestClient instance for making HTTP requests
   * @param successCallback - Callback function to handle successful response
   */
  static createNotifierConfiguration = async (
    request: NotifierConfigurationRequest,
    restClient: RestClient,
    successCallback: (response: NotifierConfigurationResponse) => void
  ) => {
    const requestOptions = {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify(request),
    };

    const targetURL = `${KAFKA_NOTIFIER_BASE_URL}/spring-kafka-notifier/api/v1/notifier-configurations`;
    
    await restClient.sendRequest(
      requestOptions,
      targetURL,
      async (httpResponse) => {
        const responseData = (await httpResponse.json()) as NotifierConfigurationResponse;
        successCallback(responseData);
        return {
          message: 'Notifier configuration created successfully!',
          key: new Date().getTime(),
        } as SnackbarMessage;
      }
    );
  };
}
