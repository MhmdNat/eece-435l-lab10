// Creates the admin user and the two pipeline jobs on first start.
import jenkins.model.Jenkins
import hudson.security.HudsonPrivateSecurityRealm
import hudson.security.FullControlOnceLoggedInAuthorizationStrategy
import hudson.plugins.git.GitSCM
import hudson.plugins.git.BranchSpec
import org.jenkinsci.plugins.workflow.job.WorkflowJob
import org.jenkinsci.plugins.workflow.cps.CpsScmFlowDefinition

def j = Jenkins.get()
def user = System.getenv('JENKINS_ADMIN_ID') ?: 'admin'
def pass = System.getenv('JENKINS_ADMIN_PASSWORD') ?: 'admin'

def realm = new HudsonPrivateSecurityRealm(false)
if (realm.getUser(user) == null) { realm.createAccount(user, pass) }
j.setSecurityRealm(realm)
def auth = new FullControlOnceLoggedInAuthorizationStrategy()
auth.setAllowAnonymousRead(false)
j.setAuthorizationStrategy(auth)

def repo = 'https://github.com/MhmdNat/eece-435l-lab10.git'
[
  'Python-CI-CD'         : 'Jenkinsfile_Muhammad_Al_Natour',
  'Python-CI-CD-Extended': 'Jenkinsfile_Muhammad_Al_Natour_modified'
].each { name, path ->
  if (j.getItem(name) == null) {
    def scm = new GitSCM(GitSCM.createRepoList(repo, null), [new BranchSpec('*/main')], null, null, [])
    def defn = new CpsScmFlowDefinition(scm, path)
    defn.setLightweight(true)
    def job = j.createProject(WorkflowJob, name)
    job.setDefinition(defn)
    job.save()
  }
}
j.save()
